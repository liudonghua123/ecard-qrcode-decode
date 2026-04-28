package com.unicore.qrcode.controller;

import com.unicore.qrcode.config.QrcodeProperties;
import com.unicore.qrcode.config.UnicoreProperties;
import com.unicore.qrcode.dto.*;
import com.unicore.qrcode.service.UnicoreApiService;
import com.unicore.qrcode.service.UniQrCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
public class IndexController {

    private static final Logger log = LoggerFactory.getLogger(IndexController.class);

    private final UnicoreApiService unicoreApiService;
    private final UniQrCodeService uniQrCodeService;
    private final UnicoreProperties unicoreProperties;
    private final QrcodeProperties qrcodeProperties;

    @Autowired
    public IndexController(UnicoreApiService unicoreApiService, UniQrCodeService uniQrCodeService,
                          UnicoreProperties unicoreProperties, QrcodeProperties qrcodeProperties) {
        this.unicoreApiService = unicoreApiService;
        this.uniQrCodeService = uniQrCodeService;
        this.unicoreProperties = unicoreProperties;
        this.qrcodeProperties = qrcodeProperties;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("clientId", unicoreProperties.getClientId() != null ? unicoreProperties.getClientId() : "");
        model.addAttribute("clientSecret", unicoreProperties.getClientSecret() != null ? unicoreProperties.getClientSecret() : "");
        model.addAttribute("gatewayBaseUrl", unicoreProperties.getGatewayBaseUrl());
        model.addAttribute("scope", unicoreProperties.getScope());
        model.addAttribute("appId", unicoreProperties.getAppId() != null ? unicoreProperties.getAppId() : "");
        model.addAttribute("timeOffset", qrcodeProperties.getTimeOffset());
        return "index";
    }

    @PostMapping("/api/get-token")
    @ResponseBody
    public ResponseEntity<ApiResponse<AuthTokenResponse>> getToken(@RequestBody Map<String, String> request) {
        try {
            String gatewayBaseUrl = request.get("gatewayBaseUrl");
            String clientId = request.get("clientId");
            String clientSecret = request.get("clientSecret");

            if (gatewayBaseUrl == null || gatewayBaseUrl.isEmpty()) {
                gatewayBaseUrl = unicoreProperties.getGatewayBaseUrl();
            }

            String token = unicoreApiService.getAccessToken(gatewayBaseUrl, clientId, clientSecret);
            AuthTokenResponse response = new AuthTokenResponse();
            response.setAccessToken(token);
            response.setTokenType("Bearer");
            response.setExpiresIn(3600);
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (Exception e) {
            log.error("Failed to get token", e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/api/get-system-key")
    @ResponseBody
    public ResponseEntity<ApiResponse<SystemKeyResponse>> getSystemKey(@RequestBody Map<String, String> request) {
        try {
            String gatewayBaseUrl = request.get("gatewayBaseUrl");
            String clientId = request.get("clientId");
            String clientSecret = request.get("clientSecret");
            String appId = request.get("appId");

            if (gatewayBaseUrl == null || gatewayBaseUrl.isEmpty()) {
                gatewayBaseUrl = unicoreProperties.getGatewayBaseUrl();
            }

            String token = unicoreApiService.getAccessToken(gatewayBaseUrl, clientId, clientSecret);
            SystemKeyResponse response = unicoreApiService.getSystemKey(gatewayBaseUrl, token, appId);
            if (response.getKey() != null) {
                return ResponseEntity.ok(ApiResponse.success(response));
            }
            return ResponseEntity.badRequest().body(ApiResponse.error(response.getMessage(), response));
        } catch (Exception e) {
            log.error("Failed to get system key", e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/api/decode")
    @ResponseBody
    public ResponseEntity<ApiResponse<DecodeResponse>> decode(@RequestBody DecodeRequest request) {
        try {
            Map<Integer, String> result = uniQrCodeService.decodeQrCode(
                    request.getQrData(),
                    request.getProperties(),
                    request.getClientId(),
                    request.getTimeOffset() != null ? request.getTimeOffset() : qrcodeProperties.getTimeOffset()
            );

            if (result != null) {
                DecodeResponse response = new DecodeResponse(true, result, null, null);
                return ResponseEntity.ok(ApiResponse.success(response));
            }
            return ResponseEntity.badRequest().body(ApiResponse.error("解码失败，请检查参数是否正确"));
        } catch (Exception e) {
            log.error("Failed to decode", e);
            return ResponseEntity.badRequest().body(ApiResponse.error("解码失败: " + e.getMessage()));
        }
    }

    @PostMapping("/api/clear-cache")
    @ResponseBody
    public ResponseEntity<ApiResponse<String>> clearCache() {
        unicoreApiService.clearTokenCache();
        return ResponseEntity.ok(ApiResponse.success("缓存已清除"));
    }
}