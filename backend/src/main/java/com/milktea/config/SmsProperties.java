package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "milktea.sms")
public class SmsProperties {

    private boolean enabled = true;
    private boolean devMode = true;
    private int codeLength = 6;
    private Duration codeTtl = Duration.ofMinutes(5);
    private Duration sendInterval = Duration.ofSeconds(60);
    private int dailySendLimit = 10;
    private int maxVerifyFails = 5;
    private Duration verifyLockDuration = Duration.ofMinutes(15);
    private String provider = "dev";
    private Aliyun aliyun = new Aliyun();
    private Dev dev = new Dev();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isDevMode() {
        return devMode;
    }

    public void setDevMode(boolean devMode) {
        this.devMode = devMode;
    }

    public int getCodeLength() {
        return codeLength;
    }

    public void setCodeLength(int codeLength) {
        this.codeLength = codeLength;
    }

    public Duration getCodeTtl() {
        return codeTtl;
    }

    public void setCodeTtl(Duration codeTtl) {
        this.codeTtl = codeTtl;
    }

    public Duration getSendInterval() {
        return sendInterval;
    }

    public void setSendInterval(Duration sendInterval) {
        this.sendInterval = sendInterval;
    }

    public int getDailySendLimit() {
        return dailySendLimit;
    }

    public void setDailySendLimit(int dailySendLimit) {
        this.dailySendLimit = dailySendLimit;
    }

    public int getMaxVerifyFails() {
        return maxVerifyFails;
    }

    public void setMaxVerifyFails(int maxVerifyFails) {
        this.maxVerifyFails = maxVerifyFails;
    }

    public Duration getVerifyLockDuration() {
        return verifyLockDuration;
    }

    public void setVerifyLockDuration(Duration verifyLockDuration) {
        this.verifyLockDuration = verifyLockDuration;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public Aliyun getAliyun() {
        return aliyun;
    }

    public void setAliyun(Aliyun aliyun) {
        this.aliyun = aliyun;
    }

    public Dev getDev() {
        return dev;
    }

    public void setDev(Dev dev) {
        this.dev = dev;
    }

    public static class Aliyun {
        private String accessKeyId = "";
        private String accessKeySecret = "";
        private String signName = "";
        private String templateCode = "";

        public String getAccessKeyId() {
            return accessKeyId;
        }

        public void setAccessKeyId(String accessKeyId) {
            this.accessKeyId = accessKeyId;
        }

        public String getAccessKeySecret() {
            return accessKeySecret;
        }

        public void setAccessKeySecret(String accessKeySecret) {
            this.accessKeySecret = accessKeySecret;
        }

        public String getSignName() {
            return signName;
        }

        public void setSignName(String signName) {
            this.signName = signName;
        }

        public String getTemplateCode() {
            return templateCode;
        }

        public void setTemplateCode(String templateCode) {
            this.templateCode = templateCode;
        }
    }

    public static class Dev {
        private String fixedCode = "123456";

        public String getFixedCode() {
            return fixedCode;
        }

        public void setFixedCode(String fixedCode) {
            this.fixedCode = fixedCode;
        }
    }
}
