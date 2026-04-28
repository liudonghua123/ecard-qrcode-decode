"""Data models for the QR code decoder service."""

from pydantic import BaseModel
from typing import Optional


class TokenRequest(BaseModel):
    clientId: str
    clientSecret: str
    scope: str = "door:v1:scan"
    gatewayBaseUrl: Optional[str] = None


class TokenResponse(BaseModel):
    accessToken: str
    tokenType: str = "Bearer"
    expiresIn: int = 3600


class SystemKeyRequest(BaseModel):
    clientId: str
    clientSecret: str
    scope: str = "door:v1:scan"
    appId: Optional[str] = None
    gatewayBaseUrl: Optional[str] = None


class SystemKeyResponse(BaseModel):
    key: Optional[str] = None
    offset: Optional[int] = None
    code: Optional[str] = None
    message: Optional[str] = None


class DecodeRequest(BaseModel):
    qrData: str
    properties: str
    clientId: str
    timeOffset: int = 0


class DecodeDataResponse(BaseModel):
    """Decoded QR code data with element IDs as keys."""
    pass


class DecodeResponse(BaseModel):
    success: bool
    data: Optional[dict] = None
    code: Optional[str] = None
    message: Optional[str] = None


class ApiResponse(BaseModel):
    success: bool
    message: str = "操作成功"
    data: Optional[dict] = None


# Data element names mapping
DATA_ELEMENT_NAMES = {
    1: "stuempno",
    2: "balance",
    3: "virtualphyid",
    4: "feetype",
    5: "type",
    6: "schoolcode",
    7: "sex",
    8: "tac",
}

# Chinese names for UI display
DATA_ELEMENT_CN = {
    1: "学工号",
    2: "余额",
    3: "虚拟物理卡号",
    4: "收费类别",
    5: "脱机码标志",
    6: "校区代码",
    7: "性别",
    8: "验证码",
}