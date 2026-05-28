package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * DeepSeek（OpenAI 兼容）大模型连接配置，API Key 仅通过环境变量注入。
 */
@ConfigurationProperties(prefix = "milktea.llm")
public class LlmProperties {

    private boolean enabled = true;
    private String provider = "deepseek";
    private String apiKey = "";
    private String baseUrl = "https://api.deepseek.com";
    private String model = "deepseek-chat";
    private int timeoutMs = 15_000;
    /** 单次推荐传给 LLM 的候选商品上限，控制 token 用量。 */
    private int maxCandidates = 30;
    private double temperature = 0.3;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(int timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public int getMaxCandidates() {
        return maxCandidates;
    }

    public void setMaxCandidates(int maxCandidates) {
        this.maxCandidates = maxCandidates;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    /** 是否已配置可用的 API Key。 */
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
