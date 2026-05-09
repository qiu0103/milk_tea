package com.milktea.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.milktea.config.OrderProperties;
import com.milktea.domain.CartItem;
import com.milktea.domain.CartItemStatus;
import com.milktea.domain.OrderCancelReason;
import com.milktea.domain.OrderItem;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.Product;
import com.milktea.domain.ProductOptionGroup;
import com.milktea.domain.ProductOptionValue;
import com.milktea.domain.Role;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.CartItemRepository;
import com.milktea.repository.ProductOptionValueRepository;
import com.milktea.repository.ShopOrderRepository;
import com.milktea.security.AuthUser;
import com.milktea.web.dto.CreateOrderLineRequest;
import com.milktea.web.dto.CreateOrderRequest;
import com.milktea.web.dto.OptionSnapshotEntry;
import com.milktea.web.dto.OrderDetailDto;
import com.milktea.web.dto.OrderItemDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.PayResultDto;
import com.milktea.web.dto.TeaCalendarDto;
import com.milktea.web.error.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Comparator;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderService {

    /** 与数据源 {@code serverTimezone} 一致，用于向用户展示订单时间。 */
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(DISPLAY_ZONE);

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final ShopOrderRepository shopOrderRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductService productService;
    private final ProductOptionValueRepository productOptionValueRepository;
    private final ObjectMapper objectMapper;
    private final OrderProperties orderProperties;

    public OrderService(
            ShopOrderRepository shopOrderRepository,
            CartItemRepository cartItemRepository,
            ProductService productService,
            ProductOptionValueRepository productOptionValueRepository,
            ObjectMapper objectMapper,
            OrderProperties orderProperties
    ) {
        this.shopOrderRepository = shopOrderRepository;
        this.cartItemRepository = cartItemRepository;
        this.productService = productService;
        this.productOptionValueRepository = productOptionValueRepository;
        this.objectMapper = objectMapper;
        this.orderProperties = orderProperties;
    }

    @Transactional
    public OrderDetailDto createOrder(AuthUser user, CreateOrderRequest req) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可下单");
        }
        ShopOrder order = new ShopOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(user.id());
        order.setStatus(OrderStatus.PENDING_PAYMENT);

        BigDecimal total = BigDecimal.ZERO;
        for (CreateOrderLineRequest lineReq : req.lines()) {
            Product p = productService.getSellableProductOrThrow(lineReq.productId());
            BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(lineReq.quantity()));
            total = total.add(lineTotal);

            OrderItem line = new OrderItem();
            line.setProductId(p.getId());
            line.setProductNameSnapshot(p.getName());
            line.setUnitPriceSnapshot(p.getPrice());
            line.setQuantity(lineReq.quantity());
            line.setLineTotal(lineTotal);
            line.setOptionsSnapshot(buildOptionsSnapshot(p, lineReq));
            order.addItem(line);
        }
        order.setTotalAmount(total);

        shopOrderRepository.save(order);
        return toDetail(order);
    }

    /**
     * 使用当前购物车可见明细生成订单。若行仍关联未支付订单，会先取消该订单并解除关联，再下单。
     */
    @Transactional
    public OrderDetailDto createOrderFromCart(AuthUser user) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可下单");
        }
        List<CartItem> rows = cartItemRepository.findByUserIdAndStatusInOrderByIdAsc(
                user.id(), EnumSet.of(CartItemStatus.IN_CART, CartItemStatus.PENDING_PAYMENT));
        if (rows.isEmpty()) {
            throw ApiException.badRequest("购物车为空");
        }

        Set<Long> pendingOrderIds = rows.stream()
                .map(CartItem::getOrder)
                .filter(Objects::nonNull)
                .map(ShopOrder::getId)
                .collect(Collectors.toSet());

        Instant now = Instant.now();
        for (Long oid : pendingOrderIds) {
            ShopOrder o = shopOrderRepository.findByIdAndUserId(oid, user.id())
                    .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
            if (o.getStatus() != OrderStatus.PENDING_PAYMENT) {
                throw ApiException.conflict("购物车数据已过期，请刷新后重试");
            }
            revertCartItemsForCancelledOrder(oid);
            o.setStatus(OrderStatus.CANCELLED);
            o.setUpdatedAt(now);
            shopOrderRepository.save(o);
        }

        rows = cartItemRepository.findByUserIdAndStatusInOrderByIdAsc(
                        user.id(), EnumSet.of(CartItemStatus.IN_CART, CartItemStatus.PENDING_PAYMENT))
                .stream()
                .filter(c -> c.getOrder() == null)
                .toList();
        if (rows.isEmpty()) {
            throw ApiException.badRequest("购物车为空");
        }

        ShopOrder order = new ShopOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(user.id());
        order.setStatus(OrderStatus.PENDING_PAYMENT);

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem row : rows) {
            List<Long> optIds = parseCartOptionIds(row.getSelectedOptionValueIdsJson());
            CreateOrderLineRequest lineReq = new CreateOrderLineRequest(row.getProductId(), row.getQuantity(), optIds);
            Product p = productService.getSellableProductOrThrow(lineReq.productId());
            BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(lineReq.quantity()));
            total = total.add(lineTotal);

            OrderItem line = new OrderItem();
            line.setProductId(p.getId());
            line.setProductNameSnapshot(p.getName());
            line.setUnitPriceSnapshot(p.getPrice());
            line.setQuantity(lineReq.quantity());
            line.setLineTotal(lineTotal);
            line.setOptionsSnapshot(buildOptionsSnapshot(p, lineReq));
            order.addItem(line);
        }
        order.setTotalAmount(total);
        shopOrderRepository.save(order);

        Instant attachTime = Instant.now();
        for (CartItem row : rows) {
            row.setOrder(order);
            row.setUpdatedAt(attachTime);
        }
        cartItemRepository.saveAll(rows);

        return toDetail(order);
    }

    /** 校验可售商品规格并生成快照 JSON（无规格为 {@code null}），供购物车写入展示文案与后端校验共用。 */
    public String validateOptionsAndSnapshotForProduct(Product p, List<Long> selectedOptionValueIds) {
        return buildOptionsSnapshot(p, new CreateOrderLineRequest(p.getId(), 1, selectedOptionValueIds));
    }

    public PageResponse<OrderDetailDto> listMyOrders(AuthUser user, int page, int size) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可查看本人订单");
        }
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ShopOrder> result = shopOrderRepository.findByUserIdOrderByCreatedAtDesc(user.id(), pr);
        return mapPage(result);
    }

    /**
     * 按 {@link #DISPLAY_ZONE} 日历日汇总「已支付」订单日，用于顾客端奶茶月历；仅允许当前月及往前共 6 个自然月。
     */
    public TeaCalendarDto listTeaCalendar(AuthUser user, int year, int month) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可使用奶茶日历");
        }
        YearMonth nowYm = YearMonth.now(DISPLAY_ZONE);
        YearMonth requested;
        try {
            requested = YearMonth.of(year, month);
        } catch (Exception ex) {
            throw ApiException.badRequest("无效的年月");
        }
        if (requested.isAfter(nowYm)) {
            throw ApiException.badRequest("不能查看未到来的月份");
        }
        YearMonth earliest = nowYm.minusMonths(5);
        if (requested.isBefore(earliest)) {
            throw ApiException.badRequest("最多可查看最近 6 个月的记录");
        }

        Instant start = requested.atDay(1).atStartOfDay(DISPLAY_ZONE).toInstant();
        Instant end = requested.plusMonths(1).atDay(1).atStartOfDay(DISPLAY_ZONE).toInstant();
        List<ShopOrder> paid = shopOrderRepository.findByUserIdAndStatusAndPaidAtGreaterThanEqualAndPaidAtLessThan(
                user.id(), OrderStatus.PAID, start, end);
        List<Integer> days = paid.stream()
                .map(o -> o.getPaidAt().atZone(DISPLAY_ZONE).toLocalDate().getDayOfMonth())
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
        return new TeaCalendarDto(requested.getYear(), requested.getMonthValue(), days);
    }

    public PageResponse<OrderDetailDto> listAllForAdmin(int page, int size) {
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ShopOrder> result = shopOrderRepository.findAllByOrderByCreatedAtDesc(pr);
        return mapPage(result);
    }

    public OrderDetailDto getOrder(AuthUser viewer, Long orderId) {
        ShopOrder order = shopOrderRepository.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("订单不存在"));
        if (viewer.role() == Role.ADMIN) {
            return toDetail(order);
        }
        if (viewer.role() == Role.CUSTOMER) {
            if (!order.getUserId().equals(viewer.id())) {
                throw ApiException.forbidden("不可查看他人订单");
            }
            return toDetail(order);
        }
        throw ApiException.forbidden("无权限");
    }

    @Transactional
    public PayResultDto pay(AuthUser user, Long orderId) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可支付");
        }
        ShopOrder order = shopOrderRepository.findByIdAndUserId(orderId, user.id())
                .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
        if (order.getStatus() == OrderStatus.PAID) {
            return new PayResultDto(order.getId(), order.getOrderNo(), order.getStatus().name(), true);
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("订单状态不可支付");
        }
        Instant now = Instant.now();
        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(now);
        order.setUpdatedAt(now);
        shopOrderRepository.save(order);
        markCartItemsPaidForOrder(order.getId());
        return new PayResultDto(order.getId(), order.getOrderNo(), order.getStatus().name(), false);
    }

    /**
     * 支付完成后，在配置的短时窗口内由用户主动退单；超时则不可调用成功。
     */
    @Transactional
    public OrderDetailDto cancelPaidOrderWithinWindow(AuthUser user, Long orderId) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可退单");
        }
        ShopOrder order = shopOrderRepository.findByIdAndUserId(orderId, user.id())
                .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
        if (order.getStatus() == OrderStatus.USER_CANCELLED_AFTER_PAY) {
            return toDetail(order);
        }
        if (order.getStatus() != OrderStatus.PAID) {
            throw ApiException.conflict("当前订单状态不可退单");
        }
        if (order.getPaidAt() == null) {
            throw ApiException.conflict("订单缺少支付时间，无法退单");
        }
        Duration window = orderProperties.getCancelAfterPayWindow();
        Instant deadline = order.getPaidAt().plus(window);
        Instant now = Instant.now();
        if (!now.isBefore(deadline)) {
            throw ApiException.conflict("已超过支付后退单时限");
        }
        order.setStatus(OrderStatus.USER_CANCELLED_AFTER_PAY);
        order.setCancelledAt(now);
        order.setCancelReason(OrderCancelReason.USER_PAY_WINDOW);
        order.setUpdatedAt(now);
        revertPaidCartItemsAfterUserCancelledPaidOrder(order.getId());
        shopOrderRepository.save(order);
        return toDetail(order);
    }

    /**
     * 将创建时间早于 {@code createdBefore} 的待支付订单置为已取消（供定时任务调用）。
     */
    @Transactional
    public void cancelPendingPaymentOrdersCreatedBefore(Instant createdBefore) {
        List<ShopOrder> stale = shopOrderRepository.findAllByStatusAndCreatedAtBefore(
                OrderStatus.PENDING_PAYMENT, createdBefore);
        if (stale.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (ShopOrder order : stale) {
            revertCartItemsForCancelledOrder(order.getId());
            order.setStatus(OrderStatus.CANCELLED);
            order.setUpdatedAt(now);
        }
        shopOrderRepository.saveAll(stale);
    }

    private List<Long> parseCartOptionIds(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("购物车选项数据无效");
        }
    }

    private void markCartItemsPaidForOrder(Long orderId) {
        List<CartItem> items = cartItemRepository.findByOrderId(orderId);
        if (items.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (CartItem c : items) {
            if (c.getStatus() == CartItemStatus.PAID) {
                continue;
            }
            c.setStatus(CartItemStatus.PAID);
            c.setUpdatedAt(now);
        }
        cartItemRepository.saveAll(items);
    }

    /** 已支付订单被用户限时退单后，恢复购物车行为 PAID 的行 */
    private void revertPaidCartItemsAfterUserCancelledPaidOrder(Long orderId) {
        List<CartItem> items = cartItemRepository.findByOrderId(orderId);
        if (items.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (CartItem c : items) {
            if (c.getStatus() != CartItemStatus.PAID) {
                continue;
            }
            c.setStatus(CartItemStatus.IN_CART);
            c.setOrder(null);
            c.setUpdatedAt(now);
        }
        cartItemRepository.saveAll(items);
    }

    private void revertCartItemsForCancelledOrder(Long orderId) {
        List<CartItem> items = cartItemRepository.findByOrderId(orderId);
        if (items.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (CartItem c : items) {
            if (c.getStatus() == CartItemStatus.PAID) {
                continue;
            }
            c.setStatus(CartItemStatus.IN_CART);
            c.setOrder(null);
            c.setUpdatedAt(now);
        }
        cartItemRepository.saveAll(items);
    }

    private String generateOrderNo() {
        return "MT" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase();
    }

    /**
     * 校验顾客提交的选项 ID：无规格栏则不得提交选项；有规格栏则每组恰好一项且均属该商品。
     * 返回订单行快照 JSON（{@link com.milktea.web.dto.OptionSnapshotEntry} 数组），无规格时返回 {@code null}。
     */
    private String buildOptionsSnapshot(Product p, CreateOrderLineRequest lineReq) {
        List<ProductOptionGroup> groups = p.getOptionGroups();
        List<Long> submitted = lineReq.selectedOptionValueIds();

        if (groups.isEmpty()) {
            if (!submitted.isEmpty()) {
                throw ApiException.badRequest("该商品未配置规格选项");
            }
            return null;
        }

        if (submitted.size() != groups.size()) {
            throw ApiException.badRequest("请为每个规格栏选择一项");
        }

        List<ProductOptionValue> resolved = productOptionValueRepository.findAllById(submitted);
        if (resolved.size() != submitted.size()) {
            throw ApiException.badRequest("包含无效的选项");
        }

        if (new HashSet<>(submitted).size() != submitted.size()) {
            throw ApiException.badRequest("选项不能重复");
        }

        Map<Long, ProductOptionValue> byGroupId = new HashMap<>();
        for (ProductOptionValue v : resolved) {
            if (!v.getGroup().getProduct().getId().equals(p.getId())) {
                throw ApiException.badRequest("选项不属于该商品");
            }
            Long gid = v.getGroup().getId();
            if (byGroupId.put(gid, v) != null) {
                throw ApiException.badRequest("同一规格栏只能选一项");
            }
        }

        for (ProductOptionGroup g : groups) {
            if (!byGroupId.containsKey(g.getId())) {
                throw ApiException.badRequest("请为每个规格栏选择一项");
            }
        }

        List<OptionSnapshotEntry> snapshot = groups.stream()
                .map(g -> new OptionSnapshotEntry(g.getName(), byGroupId.get(g.getId()).getLabel()))
                .toList();

        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("序列化规格快照失败", e);
        }
    }

    private OrderDetailDto toDetail(ShopOrder o) {
        var items = o.getItems().stream()
                .map(this::toItemDto)
                .toList();
        String paidAt = o.getPaidAt() != null ? formatInstant(o.getPaidAt()) : null;
        Instant now = Instant.now();
        Duration cancelWindow = orderProperties.getCancelAfterPayWindow();
        boolean canCancelAfterPay = false;
        String refundableUntil = null;
        if (o.getStatus() == OrderStatus.PAID && o.getPaidAt() != null) {
            Instant until = o.getPaidAt().plus(cancelWindow);
            refundableUntil = formatInstant(until);
            canCancelAfterPay = now.isBefore(until);
        }
        String cancelledAt = o.getCancelledAt() != null ? formatInstant(o.getCancelledAt()) : null;
        String cancelReason = o.getCancelReason() != null ? o.getCancelReason().name() : null;
        return new OrderDetailDto(
                o.getId(),
                o.getOrderNo(),
                o.getUserId(),
                o.getStatus().name(),
                o.getTotalAmount(),
                formatInstant(o.getCreatedAt()),
                formatInstant(o.getUpdatedAt()),
                paidAt,
                canCancelAfterPay,
                refundableUntil,
                cancelledAt,
                cancelReason,
                items
        );
    }

    private static String formatInstant(Instant i) {
        return DISPLAY_TIME.format(i);
    }

    private OrderItemDto toItemDto(OrderItem i) {
        return new OrderItemDto(
                i.getId(),
                i.getProductId(),
                i.getProductNameSnapshot(),
                i.getUnitPriceSnapshot(),
                i.getQuantity(),
                i.getLineTotal(),
                i.getOptionsSnapshot()
        );
    }

    private int normalizePage(int page) {
        return Math.max(0, page);
    }

    private int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    private PageResponse<OrderDetailDto> mapPage(Page<ShopOrder> page) {
        return new PageResponse<>(
                page.getContent().stream().map(this::toDetail).toList(),
                page.getTotalElements(),
                page.getNumber(),
                page.getSize(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
