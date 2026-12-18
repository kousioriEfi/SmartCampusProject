"""
replicate.py
Αντιγράφει δεδομένα από το smartdata.hua.gr στο τοπικό ThingsBoard.

- Την 1η φορά: φέρνει τις τελευταίες DAYS_BACK μέρες.
- Μετά: κάθε POLL_SECONDS φέρνει μόνο τα ΚΑΙΝΟΥΡΓΙΑ (live).
- Σταματάς με Ctrl + C. Την επόμενη φορά συνεχίζει από εκεί που έμεινε.

Τρέξιμο:  python replicate.py
"""

import os
import csv
import json
import time
import httpx
from dotenv import load_dotenv

# ---------------------------------------------------------
# 1. Ρυθμίσεις
# ---------------------------------------------------------
load_dotenv()

SD_URL = os.getenv("TB_HOST", "https://smartdata.hua.gr")
SD_USERNAME = os.getenv("TB_USERNAME")
SD_PASSWORD = os.getenv("TB_PASSWORD")
LOCAL_URL = os.getenv("LOCAL_TB_URL", "http://localhost:8080")

DEVICES_FILE = "devices.csv"     # φτιάχνεται από το make_devices_csv.py
STATE_FILE = "last_sync.json"    # θυμάται μέχρι πού έχει αντιγράψει
DAYS_BACK = 30                   # πόσες μέρες πίσω την 1η φορά
POLL_SECONDS = 120               # κάθε πόσο ελέγχει για καινούργια

DAY_MS = 24 * 60 * 60 * 1000


# ---------------------------------------------------------
# 2. Αρχεία: συσκευές και «μέχρι πού έφτασα»
# ---------------------------------------------------------
def load_devices():
    with open(DEVICES_FILE, encoding="utf-8") as f:
        return list(csv.DictReader(f))


def load_state():
    if os.path.exists(STATE_FILE):
        with open(STATE_FILE, encoding="utf-8") as f:
            return json.load(f)
    return {}


def save_state(state):
    with open(STATE_FILE, "w", encoding="utf-8") as f:
        json.dump(state, f, indent=2)


# ---------------------------------------------------------
# 3. Κλήσεις στο smartdata
# ---------------------------------------------------------
class SmartData:
    def __init__(self, client):
        self.client = client
        self.jwt = None
        self.login()

    def login(self):
        r = self.client.post(
            f"{SD_URL}/api/auth/login",
            json={"username": SD_USERNAME, "password": SD_PASSWORD},
        )
        r.raise_for_status()
        self.jwt = r.json()["token"]

    def get(self, path, params=None):
        """GET με αυτόματο ξανά-login αν έληξε το token (401)."""
        for _ in range(2):
            r = self.client.get(
                f"{SD_URL}{path}",
                headers={"X-Authorization": f"Bearer {self.jwt}"},
                params=params,
            )
            if r.status_code == 401:
                self.login()
                continue
            r.raise_for_status()
            return r.json()
        r.raise_for_status()

    def all_keys(self, device_id):
        return self.get(f"/api/plugins/telemetry/DEVICE/{device_id}/keys/timeseries")

    def timeseries(self, device_id, keys, start_ts, end_ts):
        return self.get(
            f"/api/plugins/telemetry/DEVICE/{device_id}/values/timeseries",
            params={
                "keys": ",".join(keys),
                "startTs": start_ts,
                "endTs": end_ts,
                "agg": "NONE",
                "limit": 50000,
            },
        )


# ---------------------------------------------------------
# 4. Από «ανά κλειδί» σε «ανά χρονική στιγμή»
# ---------------------------------------------------------
def group_by_ts(data):
    by_ts = {}
    for key, points in data.items():
        for p in points:
            by_ts.setdefault(p["ts"], {})[key] = p["value"]
    return [{"ts": ts, "values": vals} for ts, vals in sorted(by_ts.items())]


# ---------------------------------------------------------
# 5. Αποστολή στο τοπικό
# ---------------------------------------------------------
def push_local(client, token, records):
    r = client.post(f"{LOCAL_URL}/api/v1/{token}/telemetry", json=records)
    r.raise_for_status()


# ---------------------------------------------------------
# 6. Συγχρονισμός ΜΙΑΣ συσκευής από start_ts μέχρι end_ts
# ---------------------------------------------------------
def sync_device(sd, client, dev, keys, start_ts, end_ts):
    total = 0
    last_ts = None
    t = start_ts
    while t < end_ts:                       # κομμάτια της 1 μέρας
        chunk_end = min(t + DAY_MS, end_ts)
        data = sd.timeseries(dev["source_id"], keys, t, chunk_end)
        records = group_by_ts(data)
        if records:
            push_local(client, dev["token"], records)
            total += len(records)
            last_ts = records[-1]["ts"]
        t = chunk_end
    return total, last_ts


# ---------------------------------------------------------
# 7. Κυρίως πρόγραμμα
# ---------------------------------------------------------
def main():
    devices = load_devices()
    state = load_state()

    with httpx.Client(timeout=60) as client:
        sd = SmartData(client)
        print(f"Login στο smartdata: OK — {len(devices)} συσκευές")

        # Τα κλειδιά κάθε συσκευής, μία φορά στην αρχή
        keys_of = {}
        for dev in devices:
            keys_of[dev["label"]] = sd.all_keys(dev["source_id"])

        while True:
            now = int(time.time() * 1000)
            for dev in devices:
                keys = keys_of[dev["label"]]
                if not keys:
                    continue

                # Από πού ξεκινάμε: μετά την τελευταία φορά, ή DAYS_BACK πίσω
                start_ts = state.get(dev["token"], now - DAYS_BACK * DAY_MS) + 1

                try:
                    total, last_ts = sync_device(sd, client, dev, keys, start_ts, now)
                except httpx.HTTPError as e:
                    print(f"  {dev['label']}: σφάλμα — {e}")
                    continue

                if last_ts:
                    state[dev["token"]] = last_ts
                    print(f"  {dev['label']}: +{total}")
                else:
                    # Δεν ήρθε τίποτα: προχωράμε, αλλά κρατάμε 10' περιθώριο
                    state[dev["token"]] = max(start_ts - 1, now - 10 * 60 * 1000)

            save_state(state)
            print(f"[{time.strftime('%H:%M:%S')}] Έλεγχος ξανά σε {POLL_SECONDS} δευτ. (Ctrl + C για στοπ)")
            time.sleep(POLL_SECONDS)


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print("\nΣταμάτησε. Την επόμενη φορά συνεχίζει από εκεί που έμεινε.")