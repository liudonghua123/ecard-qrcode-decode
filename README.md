# 一卡通二维码解码工具

跨平台一卡通 QR 码解码服务，支持 Java、Python、Node.js 三种实现。

## 功能特性

- OAuth2 认证获取 Access Token
- 获取系统密钥串 (System Key)
- 本地离线二维码解码（基于 unicore_ffi 原生库）
- Web 界面支持图片上传、拖拽、粘贴截图自动识别二维码
- Token 缓存机制
- 跨平台支持 (Windows, Linux, macOS)

## 项目结构

```
ecard-qrcode-decode/
├── src/                    # Java Spring Boot 实现
├── python-impl/            # Python FastAPI 实现
├── node-impl/              # Node.js TypeScript 实现
├── unicore_ffi/            # 原生 C 库及头文件
│   ├── include/
│   ├── x86_64-windows/
│   ├── x86_64-linux/
│   ├── aarch64-linux/
│   └── armv7a-linux/
└── docs/                   # API 文档
```

## API 接口

所有实现提供统一的 REST API：

| 接口 | 方法 | 说明 |
|------|------|------|
| `GET /` | GET | Web 管理界面 |
| `/api/get-token` | POST | 获取 OAuth2 Access Token |
| `/api/get-system-key` | POST | 获取系统密钥串 |
| `/api/decode` | POST | 解码二维码 |
| `/api/clear-cache` | POST | 清除 Token 缓存 |

### 请求/响应示例

#### 获取 Token

```bash
curl -X POST http://localhost:8080/api/get-token \
  -H "Content-Type: application/json" \
  -d '{
    "gatewayBaseUrl": "your_gateway_base_url",
    "clientId": "your_client_id",
    "clientSecret": "your_client_secret"
  }'
```

响应：
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600
  }
}
```

#### 获取 System Key

```bash
curl -X POST http://localhost:8080/api/get-system-key \
  -H "Content-Type: application/json" \
  -d '{
    "gatewayBaseUrl": "your_gateway_base_url",
    "clientId": "your_client_id",
    "clientSecret": "your_client_secret",
    "appId": "optional_app_id"
  }'
```

响应：
```json
{
  "success": true,
  "data": {
    "key": "base64_encoded_key_string...",
    "offset": -31
  }
}
```

#### 解码二维码

```bash
curl -X POST http://localhost:8080/api/decode \
  -H "Content-Type: application/json" \
  -d '{
    "properties": "base64_encoded_key_string",
    "clientId": "your_client_id",
    "qrData": "qr_code_string_data",
    "timeOffset": 0
  }'
```

响应：
```json
{
  "success": true,
  "data": {
    "data": {
      "1": "2024001",
      "2": "100.50",
      "3": "12345678",
      "4": "1",
      "5": "0",
      "6": "01",
      "7": "M",
      "8": "A1B2C3D4"
    },
    "timestamp": 1714291200
  }
}
```

## 实现对比

| 特性 | Java | Python | Node.js |
|------|------|--------|---------|
| Web 框架 | Spring Boot | FastAPI | Fastify |
| 模板引擎 | Thymeleaf | Jinja2 | Handlebars |
| 原生绑定 | JNA | CFFI | node-ffi-rs |
| HTTP 客户端 | WebClient | httpx | axios |
| 构建工具 | Maven/Gradle | uv | npm |

## 快速开始

### Java

```bash
cd src
./mvnw spring-boot:run
# 或打包运行
./mvnw package
java -jar target/ecard-qrcode-0.0.1-SNAPSHOT.jar
```

### Python

```bash
cd python-impl
uv sync
uv run python src/main.py
# 或使用 uvicorn
uv run uvicorn src.main:app --reload --port 8080
```

### Node.js

```bash
cd node-impl
npm install
npm run dev     # 开发模式（直接运行 TS）
npm run build   # 编译
npm start       # 运行
```

## 解码结果说明

解码成功返回 8 个数据字段：

| ID | 字段名 | 说明 |
|----|--------|------|
| 1 | stuempno | 学工号 |
| 2 | balance | 余额 |
| 3 | virtualphyid | 虚拟物理卡号 |
| 4 | feetype | 收费类别 |
| 5 | type | 脱机码标志 |
| 6 | schoolcode | 校区代码 |
| 7 | sex | 性别 |
| 8 | tac | 验证码 |

## 环境变量配置

| 变量 | 说明 | 默认值 |
|------|------|--------|
| PORT | 服务端口 | 8080 |
| HOST | 服务地址 | 0.0.0.0 |
| GATEWAY_BASE_URL | 网关地址 | - |
| CLIENT_ID | 客户端ID | - |
| CLIENT_SECRET | 客户端密钥 | - |
| SCOPE | OAuth 范围 | door:v1:scan |
| APP_ID | 白名单模式应用ID | - |
| TIME_OFFSET | 时间偏移(秒) | 0 |
| NATIVE_LIB_PATH | 原生库路径 | 自动检测 |

## 原生库说明

`unicore_ffi` 是 C 语言编写的高性能解码库，通过 FFI 调用：

```c
// 创建上下文
Context* create_context_use_properties(
    const uint8_t* properties, uint32_t len,
    const uint8_t* client_id, uint32_t client_id_len);

// 解码二维码
QrData* decode_qrcode(
    const Context* ctx, const uint8_t* qrdata, size_t qr_len,
    unsigned long long sys_time, int offset);

// 获取数据
int qrdata_get_data(const Context* ctx, const QrData* qrdata, int id, uint8_t* output);

// 释放资源
void free_context(Context* ctx);
void free_qrdata(QrData* qr);
```

## 许可证

MIT License