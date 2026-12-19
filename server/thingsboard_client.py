import os
import httpx
from dotenv import load_dotenv
from fastapi import HTTPException

load_dotenv() # Load environment variables from .env file

TB_HOST = os.getenv("LOCAL_TB_URL")
TB_USERNAME = os.getenv("LOCAL_TB_USERNAME")
TB_PASSWORD = os.getenv("LOCAL_TB_PASSWORD")
LAB_GROUP_ID = "23a17480-25d9-11f0-a6f6-451660aa424d" # Lab group ID
ROOM_ASSET_ID = os.getenv("ROOM_ASSET_ID")

#get a ThingsBoard token for authentication
async def get_thingsboard_token() -> str:
    async with httpx.AsyncClient(timeout=30.0) as client: # Set a timeout of 30 seconds for the HTTP request
        try:
            response = await client.post(
                f"{TB_HOST}/api/auth/login",
                json={"username": TB_USERNAME, "password": TB_PASSWORD},
            )
            response.raise_for_status()
            return response.json()["token"]
        except (httpx.HTTPStatusError, httpx.RequestError) as e:
                print(f"Σφάλμα σύνδεσης με ThingsBoard: {e}")
                raise HTTPException(
                    status_code=502,
                    detail="Δεν είναι δυνατή η σύνδεση με το ThingsBoard",
                ) 

#get all devices in a specific entity group
async def get_group_devices(entity_group_id: str, token: str) -> list:
    async with httpx.AsyncClient(timeout=30.0) as client:
        response = await client.get(
            f"{TB_HOST}/api/entityGroup/{entity_group_id}/entities",
            params={"pageSize": 100, "page": 0},
            headers={"X-Authorization": f"Bearer {token}"},
        )
        response.raise_for_status()
        return response.json()["data"]

# Γενική συνάρτηση: ζητάει ιστορικό για μία συσκευή και ένα key
async def get_timeseries(entity_id, key, token, entity_type="DEVICE", **params):
    async with httpx.AsyncClient(timeout=30.0) as client:
        response = await client.get(
            f"{TB_HOST}/api/plugins/telemetry/{entity_type}/{entity_id}/values/timeseries",
            params={"keys": key, "useStrictDataTypes": "true", **params},
            headers={"X-Authorization": f"Bearer {token}"},
        )
        response.raise_for_status()
        return response.json().get(key, [])

async def get_latest(entity_id, keys, token, entity_type="DEVICE", **params):
    async with httpx.AsyncClient(timeout=30.0) as client:
        response = await client.get(
            f"{TB_HOST}/api/plugins/telemetry/{entity_type}/{entity_id}/values/timeseries",
            params={"keys": keys, "useStrictDataTypes": "true", **params},
            headers={"X-Authorization": f"Bearer {token}"},
        )
        response.raise_for_status()
        return response.json()

async def get_attributes(entity_id, token, entity_type="DEVICE"):
    async with httpx.AsyncClient(timeout=30.0) as client:
        response = await client.get(
            f"{TB_HOST}/api/plugins/telemetry/{entity_type}/{entity_id}/values/attributes/SERVER_SCOPE",
            headers={"X-Authorization": f"Bearer {token}"},
        )
        response.raise_for_status()
        return response.json()