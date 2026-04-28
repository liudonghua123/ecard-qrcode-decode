package com.unicore.qrcode.dto;

public class SystemKeyResponse {
    private String key;
    private int offset;
    private String code;
    private String message;

    public SystemKeyResponse() {}

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public int getOffset() { return offset; }
    public void setOffset(int offset) { this.offset = offset; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}