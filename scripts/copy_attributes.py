"""
copy_attributes.py
Αντιγράφει τα attributes των συσκευών από το smartdata.hua.gr στο τοπικό ThingsBoard.
Ταιριάζει τις συσκευές με το ΟΝΟΜΑ τους (π.χ. 24e124707e359352), που είναι ίδιο και στα δύο.
Τρέχει μία φορά (τα attributes αλλάζουν σπάνια).
"""
import os
import httpx
from dotenv import load_dotenv

load_dotenv()

SD_URL = os.getenv("TB_HOST")
SD_USER = os.getenv("TB_USERNAME")
SD_PASS = os.getenv("TB_PASSWORD")

LOCAL_URL = os.getenv("LOCAL_TB_URL")
LOCAL_USER = os.getenv("LOCAL_TB_USERNAME")
LOCAL_PASS = os.getenv("LOCAL_TB_PASSWORD")

# Attributes που τα γράφει μόνο του το ThingsBoard: δεν τα αντιγράφουμε
SKIP = {"active", "lastActivityTime", "lastConnectTime", "lastDisconnectTime", "inactivityAlarmTime"}


def login(client, url, user, password):
    r = client.post(f"{url}/api/auth/login", json={"username": user, "password": password})
    r.raise_for_status()
    return {"X-Authorization": "Bearer " + r.json()["token"]}


def local_devices(client, headers):
    """Όλες οι συσκευές του τοπικού: λεξικό όνομα -> id."""
    r = client.get(f"{LOCAL_URL}/api/tenant/devices", params={"pageSize": 100, "page": 0}, headers=headers)
    r.raise_for_status()
    return {d["name"]: d["id"]["id"] for d in r.json()["data"]}


def sd_device_id(client, headers, name):
    """Το id μιας συσκευής στο smartdata, από το όνομά της."""
    r = client.get(f"{SD_URL}/api/tenant/devices", params={"deviceName": name}, headers=headers)
    if r.status_code != 200:
        return None
    return r.json()["id"]["id"]


def read_attributes(client, headers, device_id, scope):
    """Τα attributes μιας συσκευής για ένα scope, ως λεξικό κλειδί -> τιμή."""
    r = client.get(f"{SD_URL}/api/plugins/telemetry/DEVICE/{device_id}/values/attributes/{scope}", headers=headers)
    r.raise_for_status()
    return {a["key"]: a["value"] for a in r.json() if a["key"] not in SKIP}


def main():
    with httpx.Client(timeout=30) as client:
        sd_h = login(client, SD_URL, SD_USER, SD_PASS)
        lo_h = login(client, LOCAL_URL, LOCAL_USER, LOCAL_PASS)

        devices = local_devices(client, lo_h)
        print(f"Τοπικές συσκευές: {len(devices)}")

        for name, local_id in devices.items():
            sd_id = sd_device_id(client, sd_h, name)
            if sd_id is None:
                print(f"{name}: δεν βρέθηκε στο smartdata, παραλείπεται")
                continue

            # 1) SERVER και SHARED: γράφονται με το REST API (login τοπικού)
            for scope in ("SERVER_SCOPE", "SHARED_SCOPE"):
                attrs = read_attributes(client, sd_h, sd_id, scope)
                if attrs:
                    r = client.post(f"{LOCAL_URL}/api/plugins/telemetry/DEVICE/{local_id}/attributes/{scope}",
                                    json=attrs, headers=lo_h)
                    r.raise_for_status()

            # 2) CLIENT: τα στέλνει μόνο η ίδια η συσκευή, άρα με το access token της
            attrs = read_attributes(client, sd_h, sd_id, "CLIENT_SCOPE")
            if attrs:
                r = client.get(f"{LOCAL_URL}/api/device/{local_id}/credentials", headers=lo_h)
                r.raise_for_status()
                token = r.json()["credentialsId"]
                r = client.post(f"{LOCAL_URL}/api/v1/{token}/attributes", json=attrs)
                r.raise_for_status()

            print(f"{name}: ok")


if __name__ == "__main__":
    main()