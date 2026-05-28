package com.milktea.service.llm;

/** LLM 功能关闭或未配置 API Key 时抛出，触发规则降级。 */
public class LlmDisabledException extends LlmException {

    public LlmDisabledException() {
        super("LLM 未启用或未配置");
    }
}
