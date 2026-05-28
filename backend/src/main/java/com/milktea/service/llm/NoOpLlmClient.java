package com.milktea.service.llm;

import com.milktea.service.smartorder.CatalogItem;

import java.util.List;

/** LLM 关闭时的占位实现，调用即抛 LlmDisabledException。 */
public class NoOpLlmClient implements LlmClient {

    @Override
    public boolean isConfigured() {
        return false;
    }

    @Override
    public LlmRecommendResult recommend(String userQuery, List<CatalogItem> catalog) {
        throw new LlmDisabledException();
    }
}
