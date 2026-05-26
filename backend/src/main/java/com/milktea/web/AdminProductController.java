package com.milktea.web;

import com.milktea.service.ProductService;
import com.milktea.web.dto.AdminProductRequest;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.ProductDetailDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/products")
@PreAuthorize("hasRole('ADMIN_HQ')")
public class AdminProductController {

    private final ProductService productService;

    /** 创建 AdminProductController 实例。 */
    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    /** 查询管理端商品列表。 */
    @GetMapping
    public PageResponse<ProductDetailDto> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return productService.listForAdmin(page, size);
    }

    /** 新建管理端商品。 */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDetailDto create(@Valid @RequestBody AdminProductRequest req) {
        return productService.createAdmin(req);
    }

    /** 更新管理端商品。 */
    @PutMapping("/{id}")
    public ProductDetailDto update(@PathVariable Long id, @Valid @RequestBody AdminProductRequest req) {
        return productService.updateAdmin(id, req);
    }

    /** 软删除管理端商品。 */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void softDelete(@PathVariable Long id) {
        productService.softDeleteAdmin(id);
    }
}
