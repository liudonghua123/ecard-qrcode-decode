# 一卡通二维码解码服务 API 文档

## 概述

本服务提供一卡通二维码的解码功能，支持：
- 获取 OAuth2 Access Token
- 从一卡通平台获取密钥串
- 使用本地 SDK 解码二维码数据

## 接口列表

### 1. 首页

**GET /**

返回 Web UI 界面。

---

### 2. 获取 Access Token

**POST /api/get-token**

从开放平台获取 OAuth2 访问令牌。

**请求体：**
```json
{
  "clientId": "your_client_id",
  "clientSecret": "your_client_secret",
  "gatewayBaseUrl": "http://121.48.161.185:11111"
}
```

**响应：**
```json
{
  "success": true,
  "message": "操作成功",
  "data": {
    "accessToken": "eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 1689214349
  }
}
```

---

### 3. 获取密钥串

**POST /api/get-system-key**

从一卡通平台获取解码所需的密钥串。

**请求体：**
```json
{
  "clientId": "your_client_id",
  "clientSecret": "your_client_secret",
  "gatewayBaseUrl": "http://121.48.161.185:11111",
  "appId": "your_app_id"
}
```

**响应：**
```json
{
  "success": true,
  "message": "操作成功",
  "data": {
    "key": "xhEtGJrwE6Flvr13KBIwl9F-9J4UoEiog2Ry4MXFTAWU...",
    "offset": -31
  }
}
```

---

### 4. 解码二维码

**POST /api/decode**

使用本地 SDK 解码二维码。

**请求体：**
```json
{
  "qrData": "SWL2_rTL2x7KqaESsyGmnaK-gATkWrl069-gdgCbok8zXnTl5ei7Em_khN6F8B-9DR0JmelUGTzKGxEqMUqNO1KHvlA",
  "properties": "从 get-system-key 获取的密钥串",
  "clientId": "your_client_id",
  "timeOffset": 0
}
```

**响应：**
```json
{
  "success": true,
  "message": "操作成功",
  "data": {
    "success": true,
    "data": {
      "1": "2021001234",
      "3": "0123456789ABCDEF",
      "7": "m"
    }
  }
}
```

**数据元说明：**

| ID | 名称 | 说明 |
|----|------|------|
| 1 | stuempno | 学工号 |
| 2 | balance | 余额（单位分） |
| 3 | virtualphyid | 虚拟物理卡号（16个字符，0-9A-F） |
| 4 | feetype | 收费类别（1-255整数） |
| 5 | type | 脱机码标志（2-脱机码） |
| 6 | schoolcode | 校区代码 |
| 7 | sex | 性别（m-男，f-女，o-其它） |
| 8 | tac | 验证码（最多16个字符） |

---

### 5. 清除 Token 缓存

**POST /api/clear-cache**

清除缓存的 Access Token。

---

## 后端 API 调用

### 获取 Token

**接口地址**: `POST {{gatewayBaseUrl}}/v1/auth/sign`

**请求体**:
```json
{
  "clientID": "your_client_id",
  "secret": "your_client_secret"
}
```

**成功响应**:
```json
{
  "token": "eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiJ9...",
  "expireAt": 1689214349,
  "scope": ["visitor", "door", "onecode"]
}
```

**Token 有效期**: 1小时，建议定时刷新。

### 获取系统密钥

**接口地址**: `POST {{gatewayBaseUrl}}/onecode/decode/v1/systemkey`

**请求头**:
```
Content-Type: application/json
Authorization: Bearer {{token}}
X-APPID: encode#{{clientId}}  (白名单模式需要)
```

**请求体**:
```json
{
  "timestamp": "20210824100820"
}
```

**成功响应**:
```json
{
  "key": "xhEtGJrwE6Flvr13KBIwl9F-...",
  "offset": -31
}
```

## 配置说明

### 环境变量

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| SERVER_PORT | 服务端口 | 8080 |
| GATEWAY_BASE_URL | API 网关地址 | http://121.48.161.185:11111 |
| CLIENT_ID | OAuth2 客户端 ID | - |
| CLIENT_SECRET | OAuth2 客户端密钥 | - |
| SCOPE | Scope 配置 | door:v1:scan |
| APP_ID | 白名单模式 APP ID | - |
| TIME_OFFSET | 时间偏移（秒） | 0 |

## 编译运行

### Python 实现
```bash
cd python-impl
uv sync
uv run python src/main.py
```

### Node.js 实现
```bash
cd node-impl
npm install
npm run dev
```

## 跨平台支持

支持以下平台：
- Windows x86_64
- Linux x86_64
- Linux ARM (aarch64)
- Linux ARM (armv7a)