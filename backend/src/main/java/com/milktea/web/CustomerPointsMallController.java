package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.PointsMallService;
import com.milktea.web.dto.ExchangeableCouponDto;
import com.milktea.web.dto.MyCouponDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.PointLogEntryDto;
import com.milktea.web.dto.RedeemCouponRequest;
import com.milktea.web.dto.RedeemCouponResponse;
import com.milktea.web.dto.UserExchangeEntryDto;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/customer")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerPointsMallController {

    private final PointsMallService pointsMallService;

    public CustomerPointsMallController(PointsMallService pointsMallService) {
        this.pointsMallService = pointsMallService;
    }

    @GetMapping("/points-mall/coupons")
    public List<ExchangeableCouponDto> exchangeableCoupons(@AuthenticationPrincipal AuthUser user) {
        return pointsMallService.listExchangeableCoupons(user);
    }

    @PostMapping("/points-mall/redeem")
    public RedeemCouponResponse redeem(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody RedeemCouponRequest body
    ) {
        return pointsMallService.redeemCoupon(user, body.couponId());
    }

    @GetMapping("/me/points/logs")
    public PageResponse<PointLogEntryDto> pointLogs(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return pointsMallService.listMyPointLogs(user, page, size);
    }

    @GetMapping("/me/exchanges")
    public PageResponse<UserExchangeEntryDto> exchanges(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return pointsMallService.listMyExchanges(user, page, size);
    }

    @GetMapping("/me/coupons")
    public PageResponse<MyCouponDto> myCoupons(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return pointsMallService.listMyCoupons(user, page, size);
    }
}
