package com.milktea.service;

import com.milktea.domain.Product;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.repository.ProductRepository;
import com.milktea.security.AuthUser;
import com.milktea.web.dto.AdminProductRequest;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.ProductDetailDto;
import com.milktea.web.dto.ProductSummaryDto;
import com.milktea.web.error.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int DEFAULT_PAGE_SIZE = 10;

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public PageResponse<ProductSummaryDto> listOnShelfForCustomer(AuthUser user, int page, int size) {
        if (user.role() != com.milktea.domain.Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可访问商品列表");
        }
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findByDeletedFalseAndShelfStatus(ProductShelfStatus.ON_SHELF, pr);
        return mapPage(result, this::toSummary);
    }

    public ProductDetailDto getOnShelfForCustomer(AuthUser user, Long id) {
        if (user.role() != com.milktea.domain.Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可访问商品详情");
        }
        Product p = productRepository.findByIdAndDeletedFalseAndShelfStatus(id, ProductShelfStatus.ON_SHELF)
                .orElseThrow(() -> ApiException.notFound("商品不存在或已下架"));
        return toDetail(p);
    }

    public PageResponse<ProductDetailDto> listForAdmin(int page, int size) {
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "id"));
        Page<Product> result = productRepository.findAll(pr);
        return mapPage(result, this::toDetail);
    }

    @Transactional
    public ProductDetailDto createAdmin(AdminProductRequest req) {
        Product p = new Product();
        apply(p, req);
        p.setDeleted(false);
        productRepository.save(p);
        return toDetail(p);
    }

    @Transactional
    public ProductDetailDto updateAdmin(Long id, AdminProductRequest req) {
        Product p = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        apply(p, req);
        p.setUpdatedAt(java.time.Instant.now());
        return toDetail(p);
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
    }

    private ProductSummaryDto toSummary(Product p) {
        return new ProductSummaryDto(p.getId(), p.getName(), p.getPrice(), p.getImageUrl(), p.getShelfStatus().name());
    }

    private ProductDetailDto toDetail(Product p) {
        return new ProductDetailDto(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getImageUrl(),
                p.getDescription(),
                p.getShelfStatus().name(),
                p.isDeleted(),
                p.getCreatedAt().toString(),
                p.getUpdatedAt().toString()
        );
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
