package com.unicore.qrcode.dto;

public class DecodeRequest {
    private String qrData;
    private String properties;
    private String clientId;
    private Integer timeOffset;

    public DecodeRequest() {}

    public String getQrData() { return qrData; }
    public void setQrData(String qrData) { this.qrData = qrData; }
    public String getProperties() { return properties; }
    public void setProperties(String properties) { this.properties = properties; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public Integer getTimeOffset() { return timeOffset; }
    public void setTimeOffset(Integer timeOffset) { this.timeOffset = timeOffset; }
}