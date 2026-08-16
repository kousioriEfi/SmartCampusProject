from fastapi import FastAPI
from thingsboard_client import get_tb_token

app = FastAPI()

@app.get("/")
def home():
    return {"message": "Welcome to the FastAPI application!"}

@app.get("/tb-auth-test")
async def tb_auth_test():
    token = await get_tb_token()
    return {"status": "ok", "token_preview": token[:15] + "..." }
