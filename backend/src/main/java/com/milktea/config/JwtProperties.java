package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "milktea.jwt")
public class JwtProperties {

    private String secret = "change-me";
    private long expirationMs = 86400000L;

    /** 获取secret。 */
    public String getSecret() {
        return secret;
    }

    /** 设置secret。 */
    public void setSecret(String secret) {
        this.secret = secret;
    }

    /** 获取expirationms。 */
    public long getExpirationMs() {
        return expirationMs;
    }

    /** 设置expirationms。 */
    public void setExpirationMs(long expirationMs) {
        this.expirationMs = expirationMs;
    }
}
