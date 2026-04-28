package com.unicore.qrcode.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "qrcode")
public class QrcodeProperties {
    private int timeOffset = 0;

    public int getTimeOffset() { return timeOffset; }
    public void setTimeOffset(int timeOffset) { this.timeOffset = timeOffset; }
}