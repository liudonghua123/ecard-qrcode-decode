# 一卡通二维码解码服务 - Node.js

Node.js TypeScript 实现的二维码解码服务，基于 Fastify + node-ffi-rs。

## 快速开始

```bash
cd node-impl
npm install
npm run dev     # 开发模式（直接运行 TS）
npm run build   # 编译
npm start       # 运行编译后的版本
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

- TypeScript + ESM
- Fastify (Web 框架)
- Handlebars (模板引擎)
- axios (HTTP 客户端)
- node-ffi-rs (原生库调用)
- dotenv (环境变量)

## 项目结构

```
node-impl/
├── src/
│   ├── index.ts          # 应用入口
│   ├── routes.ts         # API 路由
│   ├── native.ts         # node-ffi-rs 原生库绑定
│   └── views/            # HTML 模板
│       └── index.html
├── dist/                 # 编译输出
├── .env.example
├── tsconfig.json
└── package.json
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