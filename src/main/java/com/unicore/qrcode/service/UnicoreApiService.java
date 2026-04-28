package com.unicore.qrcode.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicore.qrcode.dto.SystemKeyResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class UnicoreApiService {

    private static final Logger log = LoggerFactory.getLogger(UnicoreApiService.class);
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    private String cachedToken;
    private long tokenExpireTime;
    private String lastGatewayBaseUrl;

    public UnicoreApiService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.webClient = WebClient.create();
    }

    /**
     * 获取 Access Token
     * API: POST {{gatewayBaseUrl}}/v1/auth/sign
     * Body: { "clientID": "...", "secret": "..." }
     */
    public String getAccessToken(String gatewayBaseUrl, String clientId, String clientSecret) {
        if (cachedToken != null && System.currentTimeMillis() < tokenExpireTime && gatewayBaseUrl.equals(lastGatewayBaseUrl)) {
            return cachedToken;
        }

        try {
            String response = webClient.post()
                    .uri(gatewayBaseUrl + "/v1/auth/sign")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"clientID\":\"" + clientId + "\",\"secret\":\"" + clientSecret + "\"}")
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(30));

            TokenResult tokenResult = objectMapper.readValue(response, TokenResult.class);

            if (tokenResult.getToken() != null) {
                cachedToken = tokenResult.getToken();
                lastGatewayBaseUrl = gatewayBaseUrl;
                tokenExpireTime = System.currentTimeMillis() + (tokenResult.getExpireAt() - 300) * 1000L;
                return cachedToken;
            }

            throw new RuntimeException("Failed to get access token");
        } catch (Exception e) {
            log.error("Error getting access token", e);
            throw new RuntimeException("Failed to get access token: " + e.getMessage());
        }
    }

    /**
     * 获取系统密钥
     * API: POST {{gatewayBaseUrl}}/onecode/decode/v1/systemkey
     * Headers: Authorization: Bearer {{token}}, X-APPID: encode#{{appId}}
     */
    public SystemKeyResponse getSystemKey(String gatewayBaseUrl, String accessToken, String appId) {
        try {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));

            WebClient.RequestBodySpec request = webClient.post()
                    .uri(gatewayBaseUrl + "/onecode/decode/v1/systemkey")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON);

            if (appId != null && !appId.isEmpty()) {
                request.header("X-APPID", "encode#" + appId);
            }

            String response = request
                    .bodyValue("{\"timestamp\":\"" + timestamp + "\"}")
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(30));

            return objectMapper.readValue(response, SystemKeyResponse.class);
        } catch (Exception e) {
            log.error("Error getting system key", e);
            SystemKeyResponse error = new SystemKeyResponse();
            error.setCode("500");
            error.setMessage("获取密钥失败: " + e.getMessage());
            return error;
        }
    }

    public void clearTokenCache() {
        cachedToken = null;
        tokenExpireTime = 0;
        lastGatewayBaseUrl = null;
    }

    // 内部类用于解析 token 响应
    private static class TokenResult {
        private String token;
        private long expireAt;

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public long getExpireAt() { return expireAt; }
        public void setExpireAt(long expireAt) { this.expireAt = expireAt; }
    }
}