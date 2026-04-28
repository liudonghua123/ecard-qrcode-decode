# 一卡通二维码解码服务 - Python

Python 实现的二维码解码服务，基于 FastAPI + CFFI。

## 快速开始

```bash
cd python-impl
uv sync
uv run python src/main.py
```

或使用 uvicorn：

```bash
uv run uvicorn src.main:app --reload --port 8080
```

访问 http://localhost:8080 打开 Web 界面。

## 环境变量

复制 `.env.example` 为 `.env` 并配置：

```env
PORT=8080
HOST=0.0.0.0
GATEWAY_BASE_URL=http://121.48.161.185:11111
CLIENT_ID=your_client_id
CLIENT_SECRET=your_client_secret
SCOPE=door:v1:scan
APP_ID=optional_app_id
TIME_OFFSET=0
NATIVE_LIB_PATH=../unicore_ffi/x86_64-windows/unicore_ffi.dll
```

## 技术栈

- Python 3.11+
- FastAPI (Web 框架)
- Jinja2 (模板引擎)
- httpx (HTTP 客户端)
- CFFI (原生库调用)
- python-dotenv (环境变量)

## 项目结构

```
python-impl/
├── src/
│   ├── main.py           # 应用入口
│   ├── routes.py         # API 路由
│   ├── models.py         # 数据模型
│   ├── native.py         # CFFI 原生库绑定
│   └── templates/        # HTML 模板
│       └── index.html
├── .env.example
└── pyproject.toml
```

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `GET /` | GET | Web 管理界面 |
| `/api/get-token` | POST | 获取 OAuth2 Access Token |
| `/api/get-system-key` | POST | 获取系统密钥串 |
| `/api/decode` | POST | 解码二维码 |
| `/api/clear-cache` | POST | 清除 Token 缓存 |

## Web 界面功能

- 配置网关地址和认证凭据
- 获取/缓存 Access Token
- 获取 System Key（自动填充到解码参数）
- 二维码图片上传/拖拽/粘贴识别
- 离线解码显示结果

## 许可证

MIT License