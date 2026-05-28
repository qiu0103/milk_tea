package com.milktea.service.llm;

import com.milktea.service.smartorder.CatalogItem;

import java.util.List;

/**
 * 大模型推荐客户端：单次调用完成意图解析 + Top3 精排。
 */
public interface LlmClient {

    boolean isConfigured();

    LlmRecommendResult recommend(String userQuery, List<CatalogItem> catalog);
}
