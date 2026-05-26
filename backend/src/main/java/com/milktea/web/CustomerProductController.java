package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.ProductService;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.ProductDetailDto;
import com.milktea.web.dto.ProductSummaryDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerProductController {

    private final ProductService productService;

    /** 创建 CustomerProductController 实例。 */
    public CustomerProductController(ProductService productService) {
        this.productService = productService;
    }

    /** 查询顾客商品列表。 */
    @GetMapping
    public PageResponse<ProductSummaryDto> list(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam Long branchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return productService.listOnShelfForCustomer(user, branchId, page, size);
    }

    /** 处理顾客商品的 detail 逻辑。 */
    @GetMapping("/{id}")
    public ProductDetailDto detail(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam Long branchId,
            @PathVariable Long id
    ) {
        return productService.getOnShelfForCustomer(user, branchId, id);
    }
}
