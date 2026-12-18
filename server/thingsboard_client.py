import os
import httpx
from dotenv import load_dotenv
from fastapi import HTTPException
import time

load_dotenv() # Load environment variables from .env file

TB_HOST = os.getenv("TB_HOST")
TB_USERNAME = os.getenv("TB_USERNAME")
TB_PASSWORD = os.getenv("TB_PASSWORD")
LAB_GROUP_ID = "23a17480-25d9-11f0-a6f6-451660aa424d" # Lab group ID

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

#get the latest telemetry data for a specific device and keys    
async def get_latest_telemetry(device_id: str, keys: str, token: str) -> dict:

    now = int(time.time() * 1000)  # Current time in milliseconds
    end_ts = now + 60 * 60 * 1000  # 1 hour after now (margin for clock differences)
    start_ts = now - 24 * 60 * 60 * 1000  # 24 hours before now
    
    async with httpx.AsyncClient(timeout=30.0) as client:
        # Make a GET request to the ThingsBoard API to retrieve telemetry data for the specified device and keys
        response = await client.get(
            f"{TB_HOST}/api/plugins/telemetry/DEVICE/{device_id}/values/timeseries",
            params={
                "keys": keys,
                "startTs": start_ts,
                "endTs": end_ts,
                "limit": 1,
                "orderBy": "DESC",
                
            },
            headers={"X-Authorization": f"Bearer {token}"},      
        )
        response.raise_for_status()
        return response.json()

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

#get occupancy readings for all desk devices in the lab group
async def get_all_desks_occupancy() -> list:
    token = await get_thingsboard_token()
    devices = await get_group_devices(LAB_GROUP_ID, token)
    desk_devices = [d for d in devices if "Desk" in d.get("label", "")]

    results = []
    for device in desk_devices:
        device_id = device["id"]["id"]
        telemetry = await get_latest_telemetry(device_id, "occupancy", token)
        occupancy_data = telemetry.get("occupancy")
        if occupancy_data:
            value = occupancy_data[0]["value"]
        else:
            value = None
        results.append({"label": device["label"], "occupancy": value})

    return results

#get indoor air quality readings for a specific device
async def get_iaq_readings(device_id: str, token: str) -> dict:
    telemetry = await get_latest_telemetry(device_id, "temperature,humidity,co2", token)
    readings = {}
    for key in ["temperature", "humidity", "co2"]:
        data = telemetry.get(key)
        readings[key] = data[0]["value"] if data else None
    return readings

#get indoor air quality readings for all IAQ devices in the lab group
async def get_all_iaq_readings() -> list:
    token = await get_thingsboard_token()
    devices = await get_group_devices(LAB_GROUP_ID, token)
    iaq_devices = [d for d in devices if "IAQ" in d.get("label", "")]

    results = []
    for device in iaq_devices:
        device_id = device["id"]["id"]
        readings = await get_iaq_readings(device_id, token)
        results.append({
            "label": device["label"],
            "temperature": readings["temperature"],
            "humidity": readings["humidity"],
            "co2": readings["co2"],
        })

    return results

#get magnet status readings for a specific device, i keep the loop to add more keys in the future
async def get_mc_readings(device_id: str, token: str) -> dict:
    telemetry = await get_latest_telemetry(device_id,"magnet_status", token)
    readings = {}
    for key in ["magnet_status"]:
        data = telemetry.get(key)
        readings[key] = data[0]["value"] if data else None  
    return readings

#get magnet status readings for all MC devices in the lab group
async def get_all_mc_readings() -> list:
    token = await get_thingsboard_token()
    devices = await get_group_devices(LAB_GROUP_ID, token)
    mc_devices = [d for d in devices if "MC" in d.get("label", "")]

    results = []
    for device in mc_devices:
        device_id = device["id"]["id"]
        readings = await get_mc_readings(device_id, token)
        results.append({
            "label": device["label"],
            "magnet_status": readings["magnet_status"],
        })

    return results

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
