import os
import httpx
from dotenv import load_dotenv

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
