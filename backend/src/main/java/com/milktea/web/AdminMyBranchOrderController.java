package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.OrderService;
import com.milktea.web.dto.OrderDetailDto;
import com.milktea.web.dto.PageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/my-branch/orders")
@PreAuthorize("hasRole('ADMIN_BRANCH')")
public class AdminMyBranchOrderController {

    private final OrderService orderService;

    public AdminMyBranchOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public PageResponse<OrderDetailDto> list(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return orderService.listOrdersForBranchAdmin(user, page, size);
    }

    @GetMapping("/{id}")
    public OrderDetailDto get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.getOrder(user, id);
    }

    /** 网点店员确认顾客已取餐，订单由制作中变为已取餐。 */
    @PostMapping("/{id}/pick-up")
    public OrderDetailDto pickUp(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.markPickedUp(user, id);
    }
}
