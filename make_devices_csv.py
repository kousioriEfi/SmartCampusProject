"""
make_devices_csv.py
Φτιάχνει το devices.csv με όλες τις συσκευές του εργαστηρίου 4.9
από το smartdata.hua.gr.

Το CSV χρησιμοποιείται:
  1. για Import στο τοπικό ThingsBoard (Devices -> + -> Import device)
  2. από το replicate.py, για να ξέρει τι να αντιγράψει

Τρέξιμο:  python make_devices_csv.py
"""

import os
import csv
import httpx
from dotenv import load_dotenv

load_dotenv()

SD_URL = os.getenv("TB_HOST", "https://smartdata.hua.gr")
SD_USERNAME = os.getenv("TB_USERNAME")
SD_PASSWORD = os.getenv("TB_PASSWORD")

LABEL_PREFIX = "F4_4.9-"      # μόνο οι συσκευές του 4.9
OUTPUT_FILE = "devices.csv"


def login(client):
    r = client.post(
        f"{SD_URL}/api/auth/login",
        json={"username": SD_USERNAME, "password": SD_PASSWORD},
    )
    r.raise_for_status()
    return r.json()["token"]


def get_all_devices(client, jwt):
    """Φέρνει όλες τις συσκευές του tenant, σελίδα-σελίδα."""
    devices = []
    page = 0
    while True:
        r = client.get(
            f"{SD_URL}/api/tenant/devices",
            headers={"X-Authorization": f"Bearer {jwt}"},
            params={"pageSize": 100, "page": page},
        )
        r.raise_for_status()
        data = r.json()
        devices.extend(data["data"])
        if not data["hasNext"]:
            break
        page += 1
    return devices


def make_token(label, used):
    """F4_4.9-Desk-1 -> desk-1  (και -b, -c... αν υπάρχει ήδη)."""
    base = label.replace(LABEL_PREFIX, "").lower()
    token = base
    suffix = ord("b")
    while token in used:
        token = f"{base}-{chr(suffix)}"
        suffix += 1
    used.add(token)
    return token


def main():
    with httpx.Client(timeout=60) as client:
        jwt = login(client)
        all_devices = get_all_devices(client, jwt)

    lab = [d for d in all_devices if (d.get("label") or "").startswith(LABEL_PREFIX)]
    lab.sort(key=lambda d: d["label"])

    used_tokens = set()
    with open(OUTPUT_FILE, "w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["name", "type", "label", "token", "source_id"])
        for d in lab:
            writer.writerow([
                d["name"],
                "default",
                d["label"],
                make_token(d["label"], used_tokens),
                d["id"]["id"],
            ])

    print(f"Γράφτηκαν {len(lab)} συσκευές στο {OUTPUT_FILE}")


if __name__ == "__main__":
    main()