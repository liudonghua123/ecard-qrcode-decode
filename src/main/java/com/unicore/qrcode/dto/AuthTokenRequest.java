package com.unicore.qrcode.dto;

public class AuthTokenRequest {
    private String clientId;
    private String clientSecret;
    private String scope;

    public AuthTokenRequest() {}

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getClientSecret() { return clientSecret; }
    public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
}