import asyncio
import httpx
from datetime import datetime, date, timedelta
from zoneinfo import ZoneInfo
from thingsboard_client import get_thingsboard_token, get_group_devices, LAB_GROUP_ID,TB_HOST

ATHENS = ZoneInfo("Europe/Athens")

# Γενική συνάρτηση: ζητάει ιστορικό για μία συσκευή και ένα key
async def get_timeseries(device_id, key, token, **params):
    async with httpx.AsyncClient(timeout=30.0) as client:
        response = await client.get(
            f"{TB_HOST}/api/plugins/telemetry/DEVICE/{device_id}/values/timeseries",
            params={"keys": key, "useStrictDataTypes": "true", **params},
            headers={"X-Authorization": f"Bearer {token}"},
        )
        response.raise_for_status()
        return response.json().get(key, [])

async def get_attributes(device_id, token, keys):
    async with httpx.AsyncClient(timeout=30.0) as client:
        response = await client.get(
            f"{TB_HOST}/api/plugins/telemetry/DEVICE/{device_id}/values/attributes/CLIENT_SCOPE",
            params={"keys": keys},
            headers={"X-Authorization": f"Bearer {token}"},
        )
        response.raise_for_status()
        return {a["key"]: a["value"] for a in response.json()}
# Ποιο key μετράει κάθε τύπος συσκευής

def key_for(label):

    if "Desk" in label:
        return "occupancy"
    if "IAQ" in label:
        return "co2"
    if "MC" in label:
        return "magnet_status"
    return None

# Milliseconds -> ημερομηνία σε ώρα Ελλάδας
def fmt(ts):
    return datetime.fromtimestamp(ts / 1000, ATHENS).strftime("%d/%m/%Y %H:%M")

async def first_last_report():
    token = await get_thingsboard_token()
    devices = await get_group_devices(LAB_GROUP_ID, token)
    now_ms = int(datetime.now(ATHENS).timestamp() * 1000)

    print(f"{'Συσκευή':22} {'Πρώτη μέτρηση':17} {'Τελευταία μέτρηση':17}")
    for d in devices:
        label = d["label"]
        key = key_for(label)
        device_id = d["id"]["id"]

        first = await get_timeseries(device_id, key, token,
                                     startTs=0, endTs=now_ms, limit=1, orderBy="ASC")
        last = await get_timeseries(device_id, key, token,
                                    startTs=0, endTs=now_ms, limit=1, orderBy="DESC")

        first_txt = fmt(first[0]["ts"]) if first else "-"
        last_txt = fmt(last[0]["ts"]) if last else "-"
        last_value = last[0]["value"] if last else "-"
        print(f"{label:22} {first_txt:17} {last_txt:17} {last_value}")

async def models_report():
    token = await get_thingsboard_token()
    devices = await get_group_devices(LAB_GROUP_ID, token)

    for d in devices:
        attrs = await get_attributes(d["id"]["id"], token, "devModel,devPosition")
        model = attrs.get("devModel", "-")
        position = attrs.get("devPosition", "-")
        print(f"{d['label']:22} {model:8} {position}")

async def day_report(device_id, key, token, day):
    start = datetime(day.year, day.month, day.day, 0, 0, tzinfo=ATHENS)
    end = start + timedelta(days=1)
    rows = await get_timeseries(device_id, key, token,
                                startTs=int(start.timestamp() * 1000),
                                endTs=int(end.timestamp() * 1000),
                                limit=10000, orderBy="ASC")

    print(f"\n{key} στις {start:%d/%m/%Y}: {len(rows)} μετρήσεις")
    prev_ts = None
    gaps = []
    for r in rows:
        gap_txt = ""
        if prev_ts is not None:
            gap = (r["ts"] - prev_ts) / 60000
            gaps.append(gap)
            gap_txt = f"+{gap:.1f} λεπτά"
        print(f"  {fmt(r['ts'])}  {r['value']:>4}  {gap_txt}")
        prev_ts = r["ts"]

    if gaps:
        print(f"  Απόσταση: ελάχιστη {min(gaps):.1f}, μέγιστη {max(gaps):.1f} λεπτά")

async def gaps_report(device_id, key, token, min_per_day):
    start = datetime(2025, 3, 17, 0, 0, tzinfo=ATHENS)
    today = datetime.now(ATHENS).replace(hour=0, minute=0, second=0, microsecond=0)
    rows = await get_timeseries(device_id, key, token,
                                startTs=int(start.timestamp() * 1000),
                                endTs=int(today.timestamp() * 1000),
                                interval=86400000, agg="COUNT", limit=10000)

    # Τι επέστρεψε το ThingsBoard: μέρα -> πλήθος μετρήσεων
    counts = {}
    for r in rows:
        day = datetime.fromtimestamp(r["ts"] / 1000, ATHENS).date()
        counts[day] = r["value"]

    # Ελέγχουμε ΟΛΕΣ τις μέρες, και αυτές που δεν επέστρεψε
    total = (today - start).days
    problems = []
    for i in range(total):
        day = (start + timedelta(days=i)).date()
        n = counts.get(day, 0)
        if n < min_per_day:
            problems.append((day, n))

    print(f"\n{key}: {total} μέρες, {len(problems)} με λιγότερες από {min_per_day} μετρήσεις")
    for day, n in problems:
        print(f"  {day:%d/%m/%Y} {day:%a}  {n}")

async def battery_report(device_id, token, start, end):
    rows = await get_timeseries(device_id, "battery", token,
                                startTs=int(start.timestamp() * 1000),
                                endTs=int(end.timestamp() * 1000),
                                interval=86400000, agg="MIN", limit=10000)

    print(f"\nΜπαταρία από {start:%d/%m/%Y} έως {end:%d/%m/%Y}")
    for r in sorted(rows, key=lambda r: r["ts"]):
        print(f"  {fmt(r['ts'])[:10]}  {r['value']}%")

async def main():
    token = await get_thingsboard_token()
    #await gaps_report("8e319610-00cf-11f0-ab2a-1bdcb487461d", "co2", token, 140)       # IAQ-1
    #await gaps_report("dfc98950-00d0-11f0-ab2a-1bdcb487461d", "co2", token, 140)       # IAQ-2
    #await gaps_report("8ae4d8c0-0253-11f0-ab2a-1bdcb487461d", "occupancy", token, 1)   # Desk-12
    await models_report()
    start = datetime(2025, 7, 10, tzinfo=ATHENS)
    end = datetime(2025, 7, 20, tzinfo=ATHENS)
    await battery_report("8e319610-00cf-11f0-ab2a-1bdcb487461d", token, start, end)   # IAQ-1
    await battery_report("dfc98950-00d0-11f0-ab2a-1bdcb487461d", token, start, end)   # IAQ-2
    # day = date(2026, 11, 26)
    # await day_report("8ae4d8c0-0253-11f0-ab2a-1bdcb487461d", "occupancy", token, day)
    # await day_report("8e319610-00cf-11f0-ab2a-1bdcb487461d", "co2", token, day)
    # await first_last_report()

asyncio.run(main())