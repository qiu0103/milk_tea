package com.milktea.service;

import com.milktea.config.InventoryProperties;
import com.milktea.domain.BranchProduct;
import com.milktea.domain.BranchSellable;
import com.milktea.domain.Product;
import com.milktea.domain.ProductOptionGroup;
import com.milktea.domain.ProductOptionValue;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.domain.Role;
import com.milktea.repository.BranchProductRepository;
import com.milktea.repository.ProductRepository;
import com.milktea.service.pickup.MysqlProductPrepStore;
import com.milktea.service.pickup.ProductPrepStore;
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
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int DEFAULT_PAGE_SIZE = 10;

    private final ProductRepository productRepository;
    private final BranchProductRepository branchProductRepository;
    private final InventoryProperties inventoryProperties;
    private final BranchGateService branchGateService;
    private final BranchCatalogService branchCatalogService;
    private final ProductPrepStore productPrepStore;
    private final ProductTagService productTagService;

    public ProductService(
            ProductRepository productRepository,
            BranchProductRepository branchProductRepository,
            InventoryProperties inventoryProperties,
            BranchGateService branchGateService,
            BranchCatalogService branchCatalogService,
            ProductPrepStore productPrepStore,
            ProductTagService productTagService
    ) {
        this.productRepository = productRepository;
        this.branchProductRepository = branchProductRepository;
        this.inventoryProperties = inventoryProperties;
        this.branchGateService = branchGateService;
        this.branchCatalogService = branchCatalogService;
        this.productPrepStore = productPrepStore;
        this.productTagService = productTagService;
    }

    public PageResponse<ProductSummaryDto> listOnShelfForCustomer(
            AuthUser user, Long branchId, int page, int size) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可访问商品列表");
        }
        branchGateService.requireOpenBranchForCustomer(branchId);
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size));
        Page<BranchProduct> result =
                branchProductRepository
                        .findByBranch_IdAndSellableStatusAndProduct_DeletedFalseAndProduct_ShelfStatusOrderByProduct_IdDesc(
                                branchId, BranchSellable.ONLINE, ProductShelfStatus.ON_SHELF, pr);
        final int thresh = inventoryProperties.getLowStockThreshold();
        return mapPage(result, bp -> toSummaryFromBranch(bp, thresh));
    }

    @Transactional(readOnly = true)
    public ProductDetailDto getOnShelfForCustomer(AuthUser user, Long branchId, Long id) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可访问商品详情");
        }
        branchGateService.requireOpenBranchForCustomer(branchId);
        BranchProduct bp =
                branchProductRepository
                        .findByBranch_IdAndProduct_Id(branchId, id)
                        .orElseThrow(() -> ApiException.notFound("商品不存在或已下架"));
        Product p = bp.getProduct();
        if (p.isDeleted()
                || p.getShelfStatus() != ProductShelfStatus.ON_SHELF
                || bp.getSellableStatus() != BranchSellable.ONLINE) {
            throw ApiException.notFound("商品不存在或已下架");
        }
        Hibernate.initialize(p.getOptionGroups());
        for (ProductOptionGroup g : p.getOptionGroups()) {
            Hibernate.initialize(g.getValues());
        }
        return toDetailCustomer(p, bp.getInventory(), bp.getDailyInventory());
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductDetailDto> listForAdmin(int page, int size) {
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findByDeletedFalse(pr);
        return mapPage(result, this::toDetailAdmin);
    }

    @Transactional
    public ProductDetailDto createAdmin(AdminProductRequest req) {
        Product p = new Product();
        apply(p, req);
        p.setDeleted(false);
        productRepository.save(p);
        productPrepStore.putPrepSeconds(p.getId(), p.getPrepSeconds());
        branchCatalogService.ensureProductRowsForEveryBranch(p);
        return toDetailAdmin(p);
    }

    @Transactional
    public ProductDetailDto updateAdmin(Long id, AdminProductRequest req) {
        Product p = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        apply(p, req);
        p.setUpdatedAt(java.time.Instant.now());
        productRepository.save(p);
        productPrepStore.putPrepSeconds(p.getId(), p.getPrepSeconds());
        branchCatalogService.syncMasterInventoryFromProductToExistingRows(p);
        return toDetailAdmin(p);
    }

    @Transactional
    public void softDeleteAdmin(Long id) {
        Product p = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        p.setDeleted(true);
        p.setUpdatedAt(java.time.Instant.now());
        productPrepStore.removePrepSeconds(id);
    }

    public Product getSellableProductOrThrow(Long productId) {
        return productRepository
                .findByIdAndDeletedFalseAndShelfStatus(productId, ProductShelfStatus.ON_SHELF)
                .orElseThrow(() -> ApiException.notFound("商品不可售"));
    }

    public Product getSellableProductForBranchOrThrow(Long branchId, Long productId) {
        Product p = getSellableProductOrThrow(productId);
        BranchProduct bp =
                branchProductRepository
                        .findByBranch_IdAndProduct_Id(branchId, productId)
                        .orElseThrow(() -> ApiException.notFound("本店暂不销售该商品"));
        if (bp.getSellableStatus() != BranchSellable.ONLINE) {
            throw ApiException.notFound("商品不可售");
        }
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
        MysqlProductPrepStore.validate(req.prepSeconds());
        p.setPrepSeconds(req.prepSeconds());
        replaceOptionGroups(p, req);
        productTagService.replaceTagsOnProduct(p, req.tagIds());
    }

    /**
     * 按请求同步规格栏：带 id 的就地更新（保留选项值 ID），未带 id 的新建；未出现的旧栏删除。
     * 避免每次保存都 orphanRemoval 重建 ID，导致购物车/待支付单里的 selectedOptionValueIds 失效。
     */
    private void replaceOptionGroups(Product p, AdminProductRequest req) {
        Map<Long, ProductOptionGroup> existingGroups = new HashMap<>();
        for (ProductOptionGroup g : p.getOptionGroups()) {
            if (g.getId() != null) {
                existingGroups.put(g.getId(), g);
            }
        }

        List<ProductOptionGroup> ordered = new ArrayList<>();
        Set<Long> retainedGroupIds = new HashSet<>();
        for (AdminOptionGroupRequest gr : req.optionGroups()) {
            ProductOptionGroup g = resolveOptionGroup(p, existingGroups, gr.id());
            if (g.getId() != null) {
                retainedGroupIds.add(g.getId());
            }
            g.setName(gr.name().trim());
            g.setSortOrder(gr.sortOrder());
            syncOptionValues(g, gr.values());
            ordered.add(g);
        }

        // 勿 clear()：orphanRemoval 会把仍要保留的栏也删掉并重建 ID
        p.getOptionGroups().removeIf(g -> g.getId() != null && !retainedGroupIds.contains(g.getId()));
        for (ProductOptionGroup g : ordered) {
            if (!p.getOptionGroups().contains(g)) {
                p.getOptionGroups().add(g);
            }
        }
        p.getOptionGroups().sort(
                (a, b) -> {
                    int bySort = Integer.compare(a.getSortOrder(), b.getSortOrder());
                    if (bySort != 0) {
                        return bySort;
                    }
                    long aid = a.getId() == null ? Long.MAX_VALUE : a.getId();
                    long bid = b.getId() == null ? Long.MAX_VALUE : b.getId();
                    return Long.compare(aid, bid);
                });
    }

    private static ProductOptionGroup resolveOptionGroup(
            Product p, Map<Long, ProductOptionGroup> existingGroups, Long requestId) {
        if (requestId != null && p.getId() != null) {
            ProductOptionGroup existing = existingGroups.get(requestId);
            if (existing != null && p.getId().equals(existing.getProduct().getId())) {
                return existing;
            }
        }
        ProductOptionGroup created = new ProductOptionGroup();
        created.setProduct(p);
        return created;
    }

    private static void syncOptionValues(ProductOptionGroup g, List<AdminOptionValueRequest> valueReqs) {
        Map<Long, ProductOptionValue> existingValues = new HashMap<>();
        for (ProductOptionValue v : g.getValues()) {
            if (v.getId() != null) {
                existingValues.put(v.getId(), v);
            }
        }

        List<ProductOptionValue> ordered = new ArrayList<>();
        Set<Long> retainedValueIds = new HashSet<>();
        for (AdminOptionValueRequest vr : valueReqs) {
            ProductOptionValue v = resolveOptionValue(g, existingValues, vr.id());
            if (v.getId() != null) {
                retainedValueIds.add(v.getId());
            }
            v.setLabel(vr.label().trim());
            v.setSortOrder(vr.sortOrder());
            ordered.add(v);
        }

        g.getValues().removeIf(v -> v.getId() != null && !retainedValueIds.contains(v.getId()));
        for (ProductOptionValue v : ordered) {
            if (!g.getValues().contains(v)) {
                g.getValues().add(v);
            }
        }
        g.getValues().sort(
                (a, b) -> {
                    int bySort = Integer.compare(a.getSortOrder(), b.getSortOrder());
                    if (bySort != 0) {
                        return bySort;
                    }
                    long aid = a.getId() == null ? Long.MAX_VALUE : a.getId();
                    long bid = b.getId() == null ? Long.MAX_VALUE : b.getId();
                    return Long.compare(aid, bid);
                });
    }

    private static ProductOptionValue resolveOptionValue(
            ProductOptionGroup g, Map<Long, ProductOptionValue> existingValues, Long requestId) {
        if (requestId != null && g.getId() != null) {
            ProductOptionValue existing = existingValues.get(requestId);
            if (existing != null && g.getId().equals(existing.getGroup().getId())) {
                return existing;
            }
        }
        ProductOptionValue created = new ProductOptionValue();
        created.setGroup(g);
        return created;
    }

    private ProductSummaryDto toSummaryFromBranch(BranchProduct bp, int lowStockThreshold) {
        Product p = bp.getProduct();
        return new ProductSummaryDto(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getImageUrl(),
                p.getShelfStatus().name(),
                bp.getInventory(),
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
                p.getPrepSeconds(),
                null,
                mapOptionGroups(p),
                productTagService.mapTags(p.getTags()));
    }

    private ProductDetailDto toDetailCustomer(Product p, int inventory, int dailyInventory) {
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
                inventory,
                dailyInventory,
                p.getPrepSeconds(),
                inventoryProperties.getLowStockThreshold(),
                mapOptionGroups(p),
                null);
    }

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
