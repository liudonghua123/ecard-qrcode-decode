package com.unicore.qrcode.dto;

public class AuthTokenResponse {
    private String accessToken;
    private String tokenType;
    private int expiresIn;
    private String error;
    private String errorDescription;

    public AuthTokenResponse() {}

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }
    public int getExpiresIn() { return expiresIn; }
    public void setExpiresIn(int expiresIn) { this.expiresIn = expiresIn; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public String getErrorDescription() { return errorDescription; }
    public void setErrorDescription(String errorDescription) { this.errorDescription = errorDescription; }
}