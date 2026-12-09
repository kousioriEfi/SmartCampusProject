import asyncio
import httpx
from datetime import datetime, date, timedelta
from zoneinfo import ZoneInfo
from thingsboard_client import get_thingsboard_token, get_group_devices, LAB_GROUP_ID,TB_HOST, get_timeseries

ATHENS = ZoneInfo("Europe/Athens")

async def main():
    token = await get_thingsboard_token()
    devices = await get_group_devices(LAB_GROUP_ID, token)
    iaq_devices = [d for d in devices if "IAQ" in d.get("label", "")]
    key = "co2"
    interval = 60 * 60 * 1000
    start = datetime(2026, 12, 7, tzinfo=ATHENS)
    end= datetime(2026, 12, 8, tzinfo=ATHENS)
    for device in iaq_devices:
        device_id = device["id"]["id"]
        label = device["label"]
        print(label,device_id)
        average = await get_timeseries(device_id, key, token,
                                        startTs=int(start.timestamp() * 1000),
                                        endTs=int(end.timestamp() * 1000),
                                        interval = interval, agg="AVG", limit=10000)
        for row in average:
            ts = row["ts"]-(interval/2)
            value = row["value"]
            print(datetime.fromtimestamp(ts / 1000, ATHENS).strftime("%H:%M"),round(value))
asyncio.run(main())