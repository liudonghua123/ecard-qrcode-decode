"""API routes for the QR code decoder service."""

import os
import time
import logging
from pathlib import Path
from dotenv import load_dotenv

# Load .env file
load_dotenv(Path(__file__).resolve().parent.parent / ".env")

from fastapi import APIRouter, HTTPException, Request
from typing import Optional

import httpx

from src.models import (
    TokenRequest,
    SystemKeyRequest,
    DecodeRequest,
    ApiResponse,
    TokenResponse,
    SystemKeyResponse,
    DecodeResponse,
)

logger = logging.getLogger(__name__)

router = APIRouter()

# Environment configuration
GATEWAY_BASE_URL = os.getenv("GATEWAY_BASE_URL", "PROVIDE_GATEWAY_BASE_URL")
CLIENT_ID = os.getenv("CLIENT_ID", "")
CLIENT_SECRET = os.getenv("CLIENT_SECRET", "")
SCOPE = os.getenv("SCOPE", "door:v1:scan")
APP_ID = os.getenv("APP_ID", "")
TIME_OFFSET = int(os.getenv("TIME_OFFSET", "0"))

# Token cache
_cached_token: Optional[str] = None
_token_expire_time: float = 0
_last_gateway_base_url: Optional[str] = None


@router.get("/")
async def index(request: Request):
    """Serve the web UI."""
    templates = request.app.state.templates
    return templates.TemplateResponse(
        request,
        "index.html",
        {
            "clientId": CLIENT_ID,
            "clientSecret": CLIENT_SECRET,
            "gatewayBaseUrl": GATEWAY_BASE_URL,
            "scope": SCOPE,
            "appId": APP_ID,
            "timeOffset": TIME_OFFSET,
        }
    )


@router.post("/api/get-token")
async def get_token(request: TokenRequest) -> ApiResponse:
    """
    Get OAuth2 access token.

    API: POST {{gatewayBaseUrl}}/v1/auth/sign
    Body: { "clientID": "...", "secret": "..." }
    Response: { "token": "...", "expireAt": 123, "scope": [...] }
    """
    try:
        gateway_base_url = request.gatewayBaseUrl or GATEWAY_BASE_URL

        async with httpx.AsyncClient(timeout=30.0) as client:
            response = await client.post(
                f"{gateway_base_url}/v1/auth/sign",
                json={
                    "clientID": request.clientId,
                    "secret": request.clientSecret,
                },
            )
            response.raise_for_status()
            result = response.json()

        if "token" in result:
            data = TokenResponse(
                accessToken=result["token"],
                tokenType="Bearer",
                expiresIn=result.get("expireAt", 3600),
            )
            return ApiResponse(success=True, message="操作成功", data=data.model_dump())
        else:
            raise HTTPException(
                status_code=400,
                detail=result.get("message", "Failed to get token"),
            )
    except httpx.HTTPError as e:
        logger.error(f"HTTP error getting token: {e}")
        return ApiResponse(success=False, message=f"获取Token失败: {str(e)}")


@router.post("/api/get-system-key")
async def get_system_key(request: SystemKeyRequest) -> ApiResponse:
    """
    Get system key from the platform.

    API: POST {{gatewayBaseUrl}}/onecode/decode/v1/systemkey
    Headers: Authorization: Bearer {{token}}, X-APPID: encode#{{clientId}}
    Body: { "timestamp": "20210824100820" }
    Response: { "key": "...", "offset": -31 }
    """
    global _cached_token, _token_expire_time, _last_gateway_base_url

    try:
        gateway_base_url = request.gatewayBaseUrl or GATEWAY_BASE_URL

        # Use cached token if available and valid
        access_token = _cached_token
        if not access_token or gateway_base_url != _last_gateway_base_url or time.time() >= _token_expire_time:
            async with httpx.AsyncClient(timeout=30.0) as client:
                token_response = await client.post(
                    f"{gateway_base_url}/v1/auth/sign",
                    json={
                        "clientID": request.clientId,
                        "secret": request.clientSecret,
                    },
                )
                token_response.raise_for_status()
                token_result = token_response.json()

            if "token" not in token_result:
                return ApiResponse(
                    success=False,
                    message=token_result.get("message", "Failed to get token"),
                )

            access_token = token_result["token"]
            _cached_token = access_token
            _last_gateway_base_url = gateway_base_url
            _token_expire_time = time.time() + (token_result.get("expireAt", 3600) - 300)

        timestamp = time.strftime("%Y%m%d%H%M%S")

        # Get system key
        headers = {"Authorization": f"Bearer {access_token}"}
        if request.appId:
            headers["X-APPID"] = f"encode#{request.appId}"
        body = {"timestamp": timestamp}

        async with httpx.AsyncClient(timeout=30.0) as client:
            key_response = await client.post(
                f"{gateway_base_url}/onecode/decode/v1/systemkey",
                headers=headers,
                json=body,
            )
            key_response.raise_for_status()
            key_result = key_response.json()

        if key_result.get("key"):
            data = SystemKeyResponse(
                key=key_result["key"],
                offset=key_result.get("offset"),
            )
            return ApiResponse(success=True, message="操作成功", data=data.model_dump())
        else:
            code = key_result.get("code", "500")
            message = key_result.get("message", "获取密钥失败")
            return ApiResponse(success=False, message=f"错误 [{code}]: {message}")
    except httpx.HTTPError as e:
        logger.error(f"HTTP error getting system key: {e}")
        return ApiResponse(success=False, message=f"获取密钥失败: {str(e)}")


@router.post("/api/decode")
async def decode_qr(request: DecodeRequest) -> ApiResponse:
    """Decode QR code using native library."""
    try:
        from src import native

        properties = request.properties.encode("utf-8")
        client_id = request.clientId.encode("utf-8")
        qr_data = request.qrData.encode("utf-8")
        sys_time = int(time.time())
        offset = request.timeOffset

        ctx = None
        qr = None

        try:
            ctx = native.create_context(properties, client_id)
            qr = native.decode_qrcode(ctx, qr_data, sys_time, offset)

            result = {}
            for element_id in range(1, 9):
                data = native.get_qrdata(ctx, qr, element_id)
                if data:
                    result[str(element_id)] = data.decode("utf-8")

            decode_response = DecodeResponse(success=True, data=result)
            return ApiResponse(
                success=True,
                message="操作成功",
                data={"success": True, "data": result},
            )
        finally:
            if ctx:
                del ctx
            if qr:
                del qr
    except Exception as e:
        logger.error(f"Error decoding QR code: {e}")
        return ApiResponse(success=False, message=f"解码失败: {str(e)}")


@router.post("/api/clear-cache")
async def clear_cache() -> ApiResponse:
    """Clear the token cache."""
    global _cached_token, _token_expire_time, _last_gateway_base_url
    _cached_token = None
    _token_expire_time = 0
    _last_gateway_base_url = None
    return ApiResponse(success=True, message="缓存已清除")