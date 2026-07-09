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
