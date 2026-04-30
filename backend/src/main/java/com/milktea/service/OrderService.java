package com.milktea.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.milktea.domain.OrderItem;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.Product;
import com.milktea.domain.ProductOptionGroup;
import com.milktea.domain.ProductOptionValue;
import com.milktea.domain.Role;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.ProductOptionValueRepository;
import com.milktea.repository.ShopOrderRepository;
import com.milktea.security.AuthUser;
import com.milktea.web.dto.CreateOrderRequest;
import com.milktea.web.dto.OptionSnapshotEntry;
import com.milktea.web.dto.OrderDetailDto;
import com.milktea.web.dto.OrderItemDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.PayResultDto;
import com.milktea.web.error.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    private final ProductService productService;
    private final ProductOptionValueRepository productOptionValueRepository;
    private final ObjectMapper objectMapper;

    public OrderService(
            ShopOrderRepository shopOrderRepository,
            ProductService productService,
            ProductOptionValueRepository productOptionValueRepository,
            ObjectMapper objectMapper
    ) {
        this.shopOrderRepository = shopOrderRepository;
        this.productService = productService;
        this.productOptionValueRepository = productOptionValueRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public OrderDetailDto createOrder(AuthUser user, CreateOrderRequest req) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可下单");
        }
        if (req.quantity() != 1) {
            throw ApiException.badRequest("当前仅支持数量为 1");
        }
        Product p = productService.getSellableProductOrThrow(req.productId());
        ShopOrder order = new ShopOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(user.id());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(req.quantity()));
        order.setTotalAmount(lineTotal);

        OrderItem line = new OrderItem();
        line.setProductId(p.getId());
        line.setProductNameSnapshot(p.getName());
        line.setUnitPriceSnapshot(p.getPrice());
        line.setQuantity(req.quantity());
        line.setLineTotal(lineTotal);
        line.setOptionsSnapshot(buildOptionsSnapshot(p, req));
        order.addItem(line);

        shopOrderRepository.save(order);
        return toDetail(order);
    }

    public PageResponse<OrderDetailDto> listMyOrders(AuthUser user, int page, int size) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可查看本人订单");
        }
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ShopOrder> result = shopOrderRepository.findByUserIdOrderByCreatedAtDesc(user.id(), pr);
        return mapPage(result);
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
        return new PayResultDto(order.getId(), order.getOrderNo(), order.getStatus().name(), false);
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
            order.setStatus(OrderStatus.CANCELLED);
            order.setUpdatedAt(now);
        }
        shopOrderRepository.saveAll(stale);
    }

    private String generateOrderNo() {
        return "MT" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase();
    }

    /**
     * 校验顾客提交的选项 ID：无规格栏则不得提交选项；有规格栏则每组恰好一项且均属该商品。
     * 返回订单行快照 JSON（{@link com.milktea.web.dto.OptionSnapshotEntry} 数组），无规格时返回 {@code null}。
     */
    private String buildOptionsSnapshot(Product p, CreateOrderRequest req) {
        List<ProductOptionGroup> groups = p.getOptionGroups();
        List<Long> submitted = req.selectedOptionValueIds();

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
        return new OrderDetailDto(
                o.getId(),
                o.getOrderNo(),
                o.getUserId(),
                o.getStatus().name(),
                o.getTotalAmount(),
                formatInstant(o.getCreatedAt()),
                formatInstant(o.getUpdatedAt()),
                paidAt,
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
