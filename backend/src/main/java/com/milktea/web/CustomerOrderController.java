package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.OrderPayIdempotencyService;
import com.milktea.service.OrderService;
import com.milktea.web.dto.CreateOrderRequest;
import com.milktea.web.dto.OrderCouponPreviewDto;
import com.milktea.web.dto.OrderCouponPreviewRequest;
import com.milktea.web.dto.OrderDetailDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.PayOrderRequest;
import com.milktea.web.dto.PayResultDto;
import com.milktea.web.dto.TeaCalendarDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerOrderController {

    private final OrderService orderService;
    private final OrderPayIdempotencyService orderPayIdempotencyService;

    public CustomerOrderController(
            OrderService orderService,
            OrderPayIdempotencyService orderPayIdempotencyService
    ) {
        this.orderService = orderService;
        this.orderPayIdempotencyService = orderPayIdempotencyService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDetailDto create(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody CreateOrderRequest req
    ) {
        return orderService.createOrder(user, req);
    }

    /** 使用服务端购物车明细下单；若行仍挂在旧订单上，会先按订单状态对齐（取消待支付、解绑已关单、补写已支付快照）再继续。 */
    @PostMapping("/from-cart")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDetailDto createFromCart(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam Long branchId
    ) {
        return orderService.createOrderFromCart(user, branchId);
    }

    @GetMapping
    public PageResponse<OrderDetailDto> list(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return orderService.listMyOrders(user, page, size);
    }

    /** 已支付订单按自然日去重后的「有喝奶茶」日（日号 1–31），供月历点亮。 */
    @GetMapping("/tea-calendar")
    public TeaCalendarDto teaCalendar(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam int year,
            @RequestParam int month
    ) {
        return orderService.listTeaCalendar(user, year, month);
    }

    @GetMapping("/{id:\\d+}")
    public OrderDetailDto get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.getOrder(user, id);
    }

    /** 切换优惠券后预览应付金额（不写库）。 */
    @PostMapping("/{id:\\d+}/coupon-preview")
    public OrderCouponPreviewDto previewCoupon(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id,
            @RequestBody(required = false) OrderCouponPreviewRequest body
    ) {
        Long userCouponId = body != null ? body.userCouponId() : null;
        return orderService.previewCoupon(user, id, userCouponId);
    }

    /** 无 body 的旧客户端视为不使用优惠券（Q6）。 */
    @PostMapping("/{id:\\d+}/pay")
    public PayResultDto pay(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long id,
            @RequestBody(required = false) PayOrderRequest body
    ) {
        Long userCouponId = body != null ? body.userCouponId() : null;
        return orderPayIdempotencyService.pay(user, id, userCouponId);
    }

    /** 支付完成后在服务端配置的时限内退单（模拟退款即时到账） */
    @PostMapping("/{id:\\d+}/cancel-after-pay")
    public OrderDetailDto cancelAfterPay(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.cancelPaidOrderWithinWindow(user, id);
    }
}
