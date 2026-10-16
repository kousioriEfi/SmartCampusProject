from fastapi import FastAPI
from thingsboard_client import get_thingsboard_token, get_latest_telemetry, get_all_desks_occupancy, get_all_iaq_readings,get_all_mc_readings
from fastapi.responses import FileResponse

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
    token = await get_thingsboard_token()
    data = await get_latest_telemetry(device_id, "occupancy", token)
    return data

@app.get("/lab-desks-occupancy")
async def lab_desks_occupancy():
    return await get_all_desks_occupancy()

@app.get("/lab-air-quality")
async def lab_air_quality():
    return await get_all_iaq_readings()

@app.get("/lab-magnet-status")
async def lab_magnet_status():
    return await get_all_mc_readings()

@app.get("/lab")
def lab_page():
    return FileResponse("lab.html")

@app.get("/lab1")
def lab1_page():
    return FileResponse("lab1.html")