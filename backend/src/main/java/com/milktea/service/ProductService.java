package com.milktea.service;

import com.milktea.config.InventoryProperties;
import com.milktea.domain.Product;
import com.milktea.domain.ProductOptionGroup;
import com.milktea.domain.ProductOptionValue;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.repository.ProductRepository;
import com.milktea.security.AuthUser;
import com.milktea.web.dto.AdminOptionGroupRequest;
import com.milktea.web.dto.AdminOptionValueRequest;
import com.milktea.web.dto.AdminProductRequest;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.ProductDetailDto;
import com.milktea.web.dto.ProductOptionGroupDto;
import com.milktea.web.dto.ProductOptionValueDto;
import com.milktea.web.dto.ProductSummaryDto;
import com.milktea.web.error.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int DEFAULT_PAGE_SIZE = 10;

    private final ProductRepository productRepository;
    private final InventoryProperties inventoryProperties;

    public ProductService(ProductRepository productRepository, InventoryProperties inventoryProperties) {
        this.productRepository = productRepository;
        this.inventoryProperties = inventoryProperties;
    }

    public PageResponse<ProductSummaryDto> listOnShelfForCustomer(AuthUser user, int page, int size) {
        if (user.role() != com.milktea.domain.Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可访问商品列表");
        }
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findByDeletedFalseAndShelfStatus(ProductShelfStatus.ON_SHELF, pr);
        final int thresh = inventoryProperties.getLowStockThreshold();
        return mapPage(result, p -> toSummary(p, thresh));
    }

    public ProductDetailDto getOnShelfForCustomer(AuthUser user, Long id) {
        if (user.role() != com.milktea.domain.Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可访问商品详情");
        }
        Product p = productRepository.findByIdAndDeletedFalseAndShelfStatus(id, ProductShelfStatus.ON_SHELF)
                .orElseThrow(() -> ApiException.notFound("商品不存在或已下架"));
        return toDetailCustomer(p);
    }

    public PageResponse<ProductDetailDto> listForAdmin(int page, int size) {
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findAll(pr);
        return mapPage(result, this::toDetailAdmin);
    }

    @Transactional
    public ProductDetailDto createAdmin(AdminProductRequest req) {
        Product p = new Product();
        apply(p, req);
        p.setDeleted(false);
        productRepository.save(p);
        return toDetailAdmin(p);
    }

    @Transactional
    public ProductDetailDto updateAdmin(Long id, AdminProductRequest req) {
        Product p = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        apply(p, req);
        p.setUpdatedAt(java.time.Instant.now());
        return toDetailAdmin(p);
    }

    @Transactional
    public void softDeleteAdmin(Long id) {
        Product p = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        p.setDeleted(true);
        p.setUpdatedAt(java.time.Instant.now());
    }

    public Product getSellableProductOrThrow(Long productId) {
        Product p = productRepository.findByIdAndDeletedFalseAndShelfStatus(productId, ProductShelfStatus.ON_SHELF)
                .orElseThrow(() -> ApiException.notFound("商品不可售"));
        return p;
    }

    private void apply(Product p, AdminProductRequest req) {
        p.setName(req.name());
        p.setPrice(req.price());
        p.setDescription(req.description() != null ? req.description() : "");
        p.setImageUrl(req.imageUrl() != null ? req.imageUrl() : "");
        p.setShelfStatus(req.shelfStatus());
        p.setInventory(req.inventory());
        p.setDailyInventory(req.dailyInventory());
        replaceOptionGroups(p, req);
    }

    /**
     * 用请求中的规格栏与选项整表替换商品原有配置（先清空再插入，依赖 orphanRemoval 删除旧数据）。
     */
    private void replaceOptionGroups(Product p, AdminProductRequest req) {
        p.getOptionGroups().clear();
        for (AdminOptionGroupRequest gr : req.optionGroups()) {
            ProductOptionGroup g = new ProductOptionGroup();
            g.setProduct(p);
            g.setName(gr.name().trim());
            g.setSortOrder(gr.sortOrder());
            for (AdminOptionValueRequest vr : gr.values()) {
                ProductOptionValue v = new ProductOptionValue();
                v.setGroup(g);
                v.setLabel(vr.label().trim());
                v.setSortOrder(vr.sortOrder());
                g.getValues().add(v);
            }
            p.getOptionGroups().add(g);
        }
    }

    private ProductSummaryDto toSummary(Product p, int lowStockThreshold) {
        return new ProductSummaryDto(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getImageUrl(),
                p.getShelfStatus().name(),
                p.getInventory(),
                lowStockThreshold);
    }

    private ProductDetailDto toDetailAdmin(Product p) {
        return new ProductDetailDto(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getImageUrl(),
                p.getDescription(),
                p.getShelfStatus().name(),
                p.isDeleted(),
                p.getCreatedAt().toString(),
                p.getUpdatedAt().toString(),
                p.getInventory(),
                p.getDailyInventory(),
                null,
                mapOptionGroups(p));
    }

    private ProductDetailDto toDetailCustomer(Product p) {
        return new ProductDetailDto(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getImageUrl(),
                p.getDescription(),
                p.getShelfStatus().name(),
                p.isDeleted(),
                p.getCreatedAt().toString(),
                p.getUpdatedAt().toString(),
                p.getInventory(),
                p.getDailyInventory(),
                inventoryProperties.getLowStockThreshold(),
                mapOptionGroups(p));
    }

    /**
     * 将持久化的规格栏、选项转为接口返回结构（顺序已由实体 {@code @OrderBy} 保证）。
     */
    private List<ProductOptionGroupDto> mapOptionGroups(Product p) {
        return p.getOptionGroups().stream()
                .map(g -> new ProductOptionGroupDto(
                        g.getId(),
                        g.getName(),
                        g.getSortOrder(),
                        g.getValues().stream()
                                .map(v -> new ProductOptionValueDto(v.getId(), v.getLabel(), v.getSortOrder()))
                                .toList()
                ))
                .toList();
    }

    private int normalizePage(int page) {
        return Math.max(0, page);
    }

    private int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    private <T, U> PageResponse<U> mapPage(Page<T> page, java.util.function.Function<T, U> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getTotalElements(),
                page.getNumber(),
                page.getSize(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
