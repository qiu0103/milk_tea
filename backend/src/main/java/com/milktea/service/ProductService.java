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

    /** 创建 ProductService 实例。 */
    public ProductService(
            ProductRepository productRepository,
            BranchProductRepository branchProductRepository,
            InventoryProperties inventoryProperties,
            BranchGateService branchGateService,
            BranchCatalogService branchCatalogService
    ) {
        this.productRepository = productRepository;
        this.branchProductRepository = branchProductRepository;
        this.inventoryProperties = inventoryProperties;
        this.branchGateService = branchGateService;
        this.branchCatalogService = branchCatalogService;
    }

    /** 查询on上下架顾客列表。 */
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

    /** 获取on上下架顾客。 */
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
        /** 转换为详情顾客。 */
        return toDetailCustomer(p, bp.getInventory(), bp.getDailyInventory());
    }

    /** 查询管理端列表。 */
    public PageResponse<ProductDetailDto> listForAdmin(int page, int size) {
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findAll(pr);
        /** 映射分页。 */
        return mapPage(result, this::toDetailAdmin);
    }

    /** 新建管理端。 */
    @Transactional
    public ProductDetailDto createAdmin(AdminProductRequest req) {
        /** 处理商品的 Product 逻辑。 */
        Product p = new Product();
        apply(p, req);
        p.setDeleted(false);
        productRepository.save(p);
        branchCatalogService.ensureProductRowsForEveryBranch(p);
        /** 转换为详情管理端。 */
        return toDetailAdmin(p);
    }

    /** 更新管理端。 */
    @Transactional
    public ProductDetailDto updateAdmin(Long id, AdminProductRequest req) {
        Product p = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        apply(p, req);
        p.setUpdatedAt(java.time.Instant.now());
        productRepository.save(p);
        branchCatalogService.syncMasterInventoryFromProductToExistingRows(p);
        /** 转换为详情管理端。 */
        return toDetailAdmin(p);
    }

    /** 软删除管理端。 */
    @Transactional
    public void softDeleteAdmin(Long id) {
        Product p = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        p.setDeleted(true);
        p.setUpdatedAt(java.time.Instant.now());
    }

    /** 获取可售商品throw。 */
    public Product getSellableProductOrThrow(Long productId) {
        return productRepository
                .findByIdAndDeletedFalseAndShelfStatus(productId, ProductShelfStatus.ON_SHELF)
                .orElseThrow(() -> ApiException.notFound("商品不可售"));
    }

    /** 获取可售商品门店throw。 */
    public Product getSellableProductForBranchOrThrow(Long branchId, Long productId) {
        /** 获取可售商品throw。 */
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

    /** 应用商品。 */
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

    /** 处理商品的 replaceOptionGroups 逻辑。 */
    private void replaceOptionGroups(Product p, AdminProductRequest req) {
        p.getOptionGroups().clear();
        for (AdminOptionGroupRequest gr : req.optionGroups()) {
            /** 处理商品的 ProductOptionGroup 逻辑。 */
            ProductOptionGroup g = new ProductOptionGroup();
            g.setProduct(p);
            g.setName(gr.name().trim());
            g.setSortOrder(gr.sortOrder());
            for (AdminOptionValueRequest vr : gr.values()) {
                /** 处理商品的 ProductOptionValue 逻辑。 */
                ProductOptionValue v = new ProductOptionValue();
                v.setGroup(g);
                v.setLabel(vr.label().trim());
                v.setSortOrder(vr.sortOrder());
                g.getValues().add(v);
            }
            p.getOptionGroups().add(g);
        }
    }

    /** 转换为摘要门店。 */
    private ProductSummaryDto toSummaryFromBranch(BranchProduct bp, int lowStockThreshold) {
        Product p = bp.getProduct();
        /** 处理商品的 ProductSummaryDto 逻辑。 */
        return new ProductSummaryDto(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getImageUrl(),
                p.getShelfStatus().name(),
                bp.getInventory(),
                lowStockThreshold);
    }

    /** 转换为详情管理端。 */
    private ProductDetailDto toDetailAdmin(Product p) {
        /** 处理商品的 ProductDetailDto 逻辑。 */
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

    /** 转换为详情顾客。 */
    private ProductDetailDto toDetailCustomer(Product p, int inventory, int dailyInventory) {
        /** 处理商品的 ProductDetailDto 逻辑。 */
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
                inventoryProperties.getLowStockThreshold(),
                mapOptionGroups(p));
    }

    /** 映射规格列表。 */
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

    /** 规范化分页。 */
    private int normalizePage(int page) {
        return Math.max(0, page);
    }

    /** 处理商品的 clampSize 逻辑。 */
    private int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    /** 映射分页。 */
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
