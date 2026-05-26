package com.milktea.web;

import com.milktea.service.CouponAdminService;
import com.milktea.web.dto.AdminCouponDto;
import com.milktea.web.dto.AdminCouponStatusPatchRequest;
import com.milktea.web.dto.AdminCouponUpsertRequest;
import com.milktea.web.dto.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/coupons")
@PreAuthorize("hasRole('ADMIN_HQ')")
public class AdminCouponController {

    private final CouponAdminService couponAdminService;

    /** 创建 AdminCouponController 实例。 */
    public AdminCouponController(CouponAdminService couponAdminService) {
        this.couponAdminService = couponAdminService;
    }

    /** 查询管理端优惠券列表。 */
    @GetMapping
    public PageResponse<AdminCouponDto> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return couponAdminService.list(page, size);
    }

    /** 新建管理端优惠券。 */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminCouponDto create(@Valid @RequestBody AdminCouponUpsertRequest req) {
        return couponAdminService.create(req);
    }

    /** 更新管理端优惠券。 */
    @PutMapping("/{id}")
    public AdminCouponDto update(@PathVariable long id, @Valid @RequestBody AdminCouponUpsertRequest req) {
        return couponAdminService.update(id, req);
    }

    /** 处理管理端优惠券的 patchStatus 逻辑。 */
    @PatchMapping("/{id}/status")
    public AdminCouponDto patchStatus(@PathVariable long id, @Valid @RequestBody AdminCouponStatusPatchRequest body) {
        return couponAdminService.patchStatus(id, body.status());
    }
}
