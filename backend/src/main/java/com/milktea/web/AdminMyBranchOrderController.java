package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.OrderService;
import com.milktea.web.dto.OrderDetailDto;
import com.milktea.web.dto.PageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/my-branch/orders")
@PreAuthorize("hasRole('ADMIN_BRANCH')")
public class AdminMyBranchOrderController {

    private final OrderService orderService;

    /** 创建 AdminMyBranchOrderController 实例。 */
    public AdminMyBranchOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** 查询管理端my门店订单列表。 */
    @GetMapping
    public PageResponse<OrderDetailDto> list(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return orderService.listOrdersForBranchAdmin(user, page, size);
    }

    /** 处理管理端my门店订单的 get 逻辑。 */
    @GetMapping("/{id}")
    public OrderDetailDto get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.getOrder(user, id);
    }
}
