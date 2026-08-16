import os
import httpx
from dotenv import load_dotenv
import time

load_dotenv()

TB_HOST = os.getenv("TB_HOST")
TB_USERNAME = os.getenv("TB_USERNAME")
TB_PASSWORD = os.getenv("TB_PASSWORD")

async def get_thingsboard_token() -> str:
    async with httpx.AsyncClient() as client:
        response = await client.post(
            f"{TB_HOST}/api/auth/login",
            json={"username": TB_USERNAME, "password": TB_PASSWORD},
        )
        response.raise_for_status()
        return response.json()["token"]


async def get_latest_telemetry(device_id: str, keys: str) -> dict:
    token = await get_thingsboard_token()
    end_ts = int(time.time() * 1000)  # Current time in milliseconds
    start_ts = end_ts - 24 * 60 * 60 * 1000  # 24 hours ago in milliseconds
    async with httpx.AsyncClient() as client:
        response = await client.get(
            f"{TB_HOST}/api/plugins/telemetry/DEVICE/{device_id}/values/timeseries",
            params={
                "keys": keys,
                "startTs": start_ts,
                "endTs": end_ts,
                "limit": 1,
                "orderBy": "DESC"
                
            },
            headers={"X-Authorization": f"Bearer {token}"},      
        )
        response.raise_for_status()
        return response.json()
    