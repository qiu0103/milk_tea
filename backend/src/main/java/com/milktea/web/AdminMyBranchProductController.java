package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.BranchProductAdminService;
import com.milktea.web.dto.BranchProductPatchRequest;
import com.milktea.web.dto.BranchProductRowDto;
import com.milktea.web.dto.PageResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/my-branch/products")
@PreAuthorize("hasRole('ADMIN_BRANCH')")
public class AdminMyBranchProductController {

    private final BranchProductAdminService branchProductAdminService;

    /** 创建 AdminMyBranchProductController 实例。 */
    public AdminMyBranchProductController(BranchProductAdminService branchProductAdminService) {
        this.branchProductAdminService = branchProductAdminService;
    }

    /** 查询管理端my门店商品列表。 */
    @GetMapping
    public PageResponse<BranchProductRowDto> list(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return branchProductAdminService.listMyBranch(user, page, size);
    }

    /** 处理管理端my门店商品的 patch 逻辑。 */
    @PutMapping("/{productId}")
    public BranchProductRowDto patch(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long productId,
            @Valid @RequestBody BranchProductPatchRequest req
    ) {
        return branchProductAdminService.patchMyBranch(user, productId, req);
    }
}
