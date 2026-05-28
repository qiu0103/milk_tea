package com.milktea.web;

import com.milktea.service.ProductTagService;
import com.milktea.web.dto.ProductTagDefinitionDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端：商品标签字典只读接口，供商品编辑页多选打标。
 */
@RestController
@RequestMapping("/api/admin/product-tags")
@PreAuthorize("hasRole('ADMIN_HQ')")
public class AdminProductTagController {

    private final ProductTagService productTagService;

    public AdminProductTagController(ProductTagService productTagService) {
        this.productTagService = productTagService;
    }

    @GetMapping
    public List<ProductTagDefinitionDto> list() {
        return productTagService.listAll();
    }
}
