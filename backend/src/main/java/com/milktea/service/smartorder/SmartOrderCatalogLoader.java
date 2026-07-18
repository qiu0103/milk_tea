package com.milktea.service.smartorder;

import com.milktea.config.LlmProperties;
import com.milktea.domain.BranchProduct;
import com.milktea.domain.BranchSellable;
import com.milktea.domain.Product;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.domain.ProductTagDefinition;
import com.milktea.repository.BranchProductRepository;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 加载当前分店可售且有库存的商品目录（含标签、规格摘要）。
 */
@Component
public class SmartOrderCatalogLoader {

    private final BranchProductRepository branchProductRepository;
    private final LlmProperties llmProperties;

    public SmartOrderCatalogLoader(BranchProductRepository branchProductRepository, LlmProperties llmProperties) {
        this.branchProductRepository = branchProductRepository;
        this.llmProperties = llmProperties;
    }

    @Transactional(readOnly = true)
    public List<CatalogItem> loadForBranch(Long branchId) {
        List<BranchProduct> rows =
                branchProductRepository.findSellableInStockCatalogForBranch(
                        branchId, BranchSellable.ONLINE, ProductShelfStatus.ON_SHELF);
        List<CatalogItem> items = new ArrayList<>();
        for (BranchProduct bp : rows) {
            Product p = bp.getProduct();
            Hibernate.initialize(p.getOptionGroups());
            for (var g : p.getOptionGroups()) {
                Hibernate.initialize(g.getValues());
            }
            items.add(toCatalogItem(p));
        }
        items.sort(Comparator.comparing(CatalogItem::productId).reversed());
        int max = llmProperties.getMaxCandidates();
        if (items.size() > max) {
            return items.subList(0, max);
        }
        return items;
    }

    private CatalogItem toCatalogItem(Product p) {
        List<String> tagCodes =
                p.getTags().stream().map(ProductTagDefinition::getCode).sorted().toList();
        List<OptionGroupSummary> groups =
                p.getOptionGroups().stream()
                        .map(
                                g ->
                                        new OptionGroupSummary(
                                                g.getName(),
                                                g.getValues().stream()
                                                        .map(
                                                                v ->
                                                                        new OptionValueSummary(
                                                                                v.getId(), v.getLabel()))
                                                        .toList()))
                        .toList();
        return new CatalogItem(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getDescription(),
                tagCodes,
                groups,
                p.getImageUrl());
    }
}
