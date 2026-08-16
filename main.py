from fastapi import FastAPI
from thingsboard_client import get_thingsboard_token, get_latest_telemetry

app = FastAPI()

@app.get("/")
def home():
    return {"message": "Welcome to the FastAPI application!"}

@app.get("/tb-auth-test")
async def tb_auth_test():
    token = await get_thingsboard_token()
    return {"status": "ok", "token_preview": token[:15] + "..." }

@app.get("/desk-occupancy/{device_id}")
async def desk_occupancy(device_id: str):
    data = await get_latest_telemetry(device_id, "occupancy")
    return data