# 一卡通二维码解码服务 - Java

Java Spring Boot 实现的二维码解码服务，基于 JNA 原生库绑定。

## 快速开始

```bash
cd src
./mvnw spring-boot:run
```

或打包运行：

```bash
./mvnw package
java -jar target/ecard-qrcode-0.0.1-SNAPSHOT.jar
```

访问 http://localhost:8080 打开 Web 界面。

## 环境变量

```env
SERVER_PORT=8080
GATEWAY_BASE_URL=http://121.48.161.185:11111
CLIENT_ID=your_client_id
CLIENT_SECRET=your_client_secret
SCOPE=door:v1:scan
APP_ID=optional_app_id
TIME_OFFSET=0
```

## 技术栈

- Java 17+
- Spring Boot 3.x (Web 框架)
- Thymeleaf (模板引擎)
- WebClient (HTTP 客户端)
- JNA (原生库调用)

## 项目结构

```
src/main/
├── java/com/unicore/qrcode/
│   ├── QrCodeApplication.java      # 应用入口
│   ├── controller/
│   │   └── IndexController.java    # Web 控制器
│   ├── service/
│   │   ├── UnicoreApiService.java  # API 服务
│   │   └── UniQrCodeService.java   # 解码服务
│   ├── config/
│   │   ├── NativeLibraryConfig.java # 原生库配置
│   │   └── UnicoreProperties.java   # 配置属性
│   └── dto/
│       └── SystemKeyResponse.java  # 数据传输对象
└── resources/
    ├── application.yml             # 配置文件
    └── templates/
        └── index.html              # HTML 模板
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

## 原生库加载

Java 版本自动从以下位置加载原生库：

- 类路径资源：`/unicore_ffi/`
- 外部目录：`./unicore_ffi/`

支持的平台：
- Windows x64: `x86_64-windows/unicore_ffi.dll`
- Linux x64: `x86_64-linux/libunicore_ffi.so`
- Linux ARM64: `aarch64-linux/libunicore_ffi.so`
- Linux ARMv7: `armv7a-linux/libunicore_ffi.so`

## 许可证

MIT License