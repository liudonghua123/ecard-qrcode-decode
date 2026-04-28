package com.unicore.qrcode.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "unicore")
public class UnicoreProperties {
    private String gatewayBaseUrl = "http://121.48.161.185:11111";
    private String clientId;
    private String clientSecret;
    private String scope = "door:v1:scan";
    private String appId;

    public String getGatewayBaseUrl() { return gatewayBaseUrl; }
    public void setGatewayBaseUrl(String gatewayBaseUrl) { this.gatewayBaseUrl = gatewayBaseUrl; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getClientSecret() { return clientSecret; }
    public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getAppId() { return appId; }
    public void setAppId(String appId) { this.appId = appId; }
}