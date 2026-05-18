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
@RequestMapping("/api/admin/branches/{branchId}/products")
@PreAuthorize("hasRole('ADMIN_HQ')")
public class AdminBranchProductController {

    private final BranchProductAdminService branchProductAdminService;

    public AdminBranchProductController(BranchProductAdminService branchProductAdminService) {
        this.branchProductAdminService = branchProductAdminService;
    }

    @GetMapping
    public PageResponse<BranchProductRowDto> list(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long branchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return branchProductAdminService.listBranchForHq(user, branchId, page, size);
    }

    @PutMapping("/{productId}")
    public BranchProductRowDto patch(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long branchId,
            @PathVariable Long productId,
            @Valid @RequestBody BranchProductPatchRequest req
    ) {
        return branchProductAdminService.patchBranchForHq(user, branchId, productId, req);
    }
}
