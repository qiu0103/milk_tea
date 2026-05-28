package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.SmartOrderService;
import com.milktea.web.dto.smartorder.SmartRecommendRequest;
import com.milktea.web.dto.smartorder.SmartRecommendResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 顾客端智能点单 API：自然语言推荐 Top3 商品。
 */
@RestController
@RequestMapping("/api/smart-order")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerSmartOrderController {

    private final SmartOrderService smartOrderService;

    public CustomerSmartOrderController(SmartOrderService smartOrderService) {
        this.smartOrderService = smartOrderService;
    }

    @PostMapping("/recommend")
    public SmartRecommendResponse recommend(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody SmartRecommendRequest request) {
        return smartOrderService.recommend(user, request);
    }
}
