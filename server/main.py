from fastapi import FastAPI
from thingsboard_client import get_thingsboard_token, get_latest, ROOM_ASSET_ID, get_attributes
import json
app = FastAPI()

desk_keys = [f"occupancy_desk{i}" for i in range(1, 33)]
mc_keys = [f"magnet_status_mc{i}" for i in range(1, 5)]
air_keys = ["co2_iaq1", "co2_iaq2", "temperature_iaq1", "temperature_iaq2","humidity_iaq1", "humidity_iaq2", "air_unsafe", "pm_level"]
NOW_KEYS = ",".join(desk_keys + mc_keys + air_keys)


@app.get("/")
def home():
    return {"message": "Welcome to the FastAPI application!"}

@app.get("/tb-auth-test")
async def tb_auth_test():
    token = await get_thingsboard_token()
    return {"status": "ok", "token_preview": token[:15] + "..." }

@app.get("/rooms/4.9/now")
async def room_now():
    token = await get_thingsboard_token()
    data = await get_latest(ROOM_ASSET_ID, NOW_KEYS, token, entity_type="ASSET")
    return data

@app.get("/rooms/4.9/profile")
async def room_profile():
    token = await get_thingsboard_token()
    data = await get_attributes(ROOM_ASSET_ID, token, entity_type="ASSET")
    
    result = {}
    for item in data:
        value = item["value"]
        if isinstance(value, str):
            value = json.loads(value)
        result[item["key"]] = value
    return result
