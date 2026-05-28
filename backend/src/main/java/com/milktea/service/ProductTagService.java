package com.milktea.service;

import com.milktea.domain.Product;
import com.milktea.domain.ProductTagDefinition;
import com.milktea.repository.ProductTagDefinitionRepository;
import com.milktea.web.dto.ProductTagDefinitionDto;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 商品标签字典查询与商品-标签关联维护。
 */
@Service
public class ProductTagService {

    private final ProductTagDefinitionRepository tagRepository;

    public ProductTagService(ProductTagDefinitionRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    /** 管理端：按分类排序返回全部标签字典。 */
    public List<ProductTagDefinitionDto> listAll() {
        return tagRepository.findAllByOrderByCategoryAscSortOrderAscIdAsc().stream()
                .map(this::toDto)
                .toList();
    }

    /**
     * 保存商品时替换其标签关联；tagIds 为空则清空。
     */
    @Transactional
    public void replaceTagsOnProduct(Product product, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            product.getTags().clear();
            return;
        }
        List<ProductTagDefinition> found = tagRepository.findByIdIn(tagIds);
        if (found.size() != tagIds.size()) {
            throw ApiException.badRequest("存在无效的标签 ID");
        }
        product.getTags().clear();
        product.getTags().addAll(new HashSet<>(found));
    }

    /** 按标签 code 替换商品关联，供种子数据与批量补标使用。 */
    @Transactional
    public void replaceTagsOnProductByCodes(Product product, List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            product.getTags().clear();
            return;
        }
        List<ProductTagDefinition> found = tagRepository.findByCodeIn(codes);
        product.getTags().clear();
        product.getTags().addAll(new HashSet<>(found));
    }

    /** 构建注入 LLM System Prompt 的标签 code→中文说明。 */
    public String buildTagLegendForPrompt() {
        StringBuilder sb = new StringBuilder();
        for (ProductTagDefinitionDto t : listAll()) {
            sb.append(t.code()).append("=").append(t.name()).append("(").append(t.category()).append("); ");
        }
        return sb.toString();
    }

    public ProductTagDefinitionDto toDto(ProductTagDefinition t) {
        return new ProductTagDefinitionDto(t.getId(), t.getCode(), t.getName(), t.getCategory(), t.getSortOrder());
    }

    public List<ProductTagDefinitionDto> mapTags(Set<ProductTagDefinition> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        return tags.stream()
                .sorted((a, b) -> {
                    int c = a.getCategory().compareTo(b.getCategory());
                    if (c != 0) {
                        return c;
                    }
                    return Integer.compare(a.getSortOrder(), b.getSortOrder());
                })
                .map(this::toDto)
                .toList();
    }
}
