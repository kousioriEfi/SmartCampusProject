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

@app.get("/desk-1-occupancy")
async def desk_1_occupancy():
    data = await get_latest_telemetry("07cb21b0-0244-11f0-ab2a-1bdcb487461d", "occupancy")
    return data