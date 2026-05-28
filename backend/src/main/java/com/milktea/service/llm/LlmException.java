package com.milktea.service.llm;

/**
 * LLM 调用失败（网络、解析、未配置等），由 SmartOrderService 捕获后走降级。
 */
public class LlmException extends RuntimeException {

    public LlmException(String message) {
        super(message);
    }

    public LlmException(String message, Throwable cause) {
        super(message, cause);
    }
}
