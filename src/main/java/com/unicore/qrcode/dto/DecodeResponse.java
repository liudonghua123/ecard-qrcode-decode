package com.unicore.qrcode.dto;

public class DecodeResponse {
    private boolean success;
    private java.util.Map<Integer, String> data;
    private String error;
    private Integer errorCode;

    public DecodeResponse() {}

    public DecodeResponse(boolean success, java.util.Map<Integer, String> data, String error, Integer errorCode) {
        this.success = success;
        this.data = data;
        this.error = error;
        this.errorCode = errorCode;
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public java.util.Map<Integer, String> getData() { return data; }
    public void setData(java.util.Map<Integer, String> data) { this.data = data; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public Integer getErrorCode() { return errorCode; }
    public void setErrorCode(Integer errorCode) { this.errorCode = errorCode; }
}