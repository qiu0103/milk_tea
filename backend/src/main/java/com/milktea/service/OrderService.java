package com.milktea.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.milktea.config.OrderProperties;
import com.milktea.config.PickupQueueProperties;
import com.milktea.domain.Branch;
import com.milktea.domain.CartItem;
import com.milktea.domain.CartItemStatus;
import com.milktea.domain.OrderCancelReason;
import com.milktea.domain.OrderItem;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.OrderStatuses;
import com.milktea.domain.Product;
import com.milktea.domain.ProductOptionGroup;
import com.milktea.domain.ProductOptionValue;
import com.milktea.domain.PointChangeType;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.domain.Role;
import com.milktea.domain.ShopOrder;
import com.milktea.domain.User;
import com.milktea.domain.UserCoupon;
import com.milktea.repository.BranchRepository;
import com.milktea.repository.CartItemRepository;
import com.milktea.repository.ProductOptionValueRepository;
import com.milktea.repository.ProductRepository;
import com.milktea.repository.ShopOrderRepository;
import com.milktea.repository.UserRepository;
import com.milktea.service.coupon.CouponSettlementMetrics;
import com.milktea.service.pickup.PickupEstimateService;
import com.milktea.service.rank.BranchSalesRankOrderSnapshot;
import com.milktea.service.rank.BranchSalesRankRedisWriter;
import com.milktea.security.AdminRoles;
import com.milktea.security.AuthUser;
import com.milktea.web.dto.BranchOrderIdDto;
import com.milktea.web.dto.CreateOrderLineRequest;
import com.milktea.web.dto.CreateOrderRequest;
import com.milktea.web.dto.OptionSnapshotEntry;
import com.milktea.web.dto.OrderCouponOptionDto;
import com.milktea.web.dto.OrderCouponPreviewDto;
import com.milktea.web.dto.OrderDetailDto;
import com.milktea.web.dto.OrderImportErrorDto;
import com.milktea.web.dto.OrderImportResultDto;
import com.milktea.web.dto.OrderItemDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.PayResultDto;
import com.milktea.web.dto.TeaCalendarDto;
import com.milktea.web.error.ApiException;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.alibaba.excel.event.AnalysisEventListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Comparator;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    /** 应付总额 → 积分：向零截断（正金额同 floor），与《消费积分》规格一致。 */
    private static int pointsFromOrderTotal(BigDecimal totalAmount) {
        if (totalAmount == null) {
            return 0;
        }
        return totalAmount.setScale(0, RoundingMode.DOWN).intValue();
    }

    private void adjustUserPointsOrThrow(Long userId, int delta, String orderNo) {
        if (delta == 0) {
            return;
        }
        PointChangeType type = delta > 0 ? PointChangeType.EARN : PointChangeType.DEDUCT;
        String remark = delta > 0 ? "订单支付积分" : "支付后退单扣回积分";
        userPointService.adjustPointsAndLog(userId, delta, type, orderNo, remark);
    }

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
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final BranchRepository branchRepository;
    private final BranchGateService branchGateService;
    private final TransactionTemplate transactionTemplate;
    private final TransactionTemplate readOnlyPrefetchTemplate;
    private final TransactionTemplate importBatchTxTemplate;
    private final ProductInventoryService productInventoryService;
    private final UserPointService userPointService;
    private final ObjectProvider<BranchSalesRankRedisWriter> rankRedisWriter;
    private final PickupEstimateService pickupEstimateService;
    private final OrderNoGenerator orderNoGenerator;
    private final PickupQueueProperties pickupQueueProperties;
    private final OrderCouponService orderCouponService;
    private final CouponSettlementMetrics couponSettlementMetrics;
    private final Executor paySideEffectExecutor;
    private final CartPaymentSideEffectService cartPaymentSideEffectService;

    public OrderService(
            ShopOrderRepository shopOrderRepository,
            CartItemRepository cartItemRepository,
            ProductService productService,
            ProductOptionValueRepository productOptionValueRepository,
            ProductRepository productRepository,
            ObjectMapper objectMapper,
            OrderProperties orderProperties,
            UserRepository userRepository,
            BranchRepository branchRepository,
            BranchGateService branchGateService,
            PlatformTransactionManager transactionManager,
            ProductInventoryService productInventoryService,
            UserPointService userPointService,
            ObjectProvider<BranchSalesRankRedisWriter> rankRedisWriter,
            PickupEstimateService pickupEstimateService,
            OrderNoGenerator orderNoGenerator,
            PickupQueueProperties pickupQueueProperties,
            OrderCouponService orderCouponService,
            CouponSettlementMetrics couponSettlementMetrics,
            @Qualifier("paySideEffectExecutor") Executor paySideEffectExecutor,
            CartPaymentSideEffectService cartPaymentSideEffectService
    ) {
        this.shopOrderRepository = shopOrderRepository;
        this.cartItemRepository = cartItemRepository;
        this.productService = productService;
        this.productOptionValueRepository = productOptionValueRepository;
        this.productRepository = productRepository;
        this.objectMapper = objectMapper;
        this.orderProperties = orderProperties;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.branchGateService = branchGateService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.readOnlyPrefetchTemplate = new TransactionTemplate(transactionManager);
        this.readOnlyPrefetchTemplate.setReadOnly(true);
        this.readOnlyPrefetchTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.importBatchTxTemplate = new TransactionTemplate(transactionManager);
        this.importBatchTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.productInventoryService = productInventoryService;
        this.userPointService = userPointService;
        this.rankRedisWriter = rankRedisWriter;
        this.pickupEstimateService = pickupEstimateService;
        this.orderNoGenerator = orderNoGenerator;
        this.pickupQueueProperties = pickupQueueProperties;
        this.orderCouponService = orderCouponService;
        this.couponSettlementMetrics = couponSettlementMetrics;
        this.paySideEffectExecutor = paySideEffectExecutor;
        this.cartPaymentSideEffectService = cartPaymentSideEffectService;
    }

    private void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    /** 事务 commit 后在线程池中异步写入销量榜（支付主路径传快照，避免再查库）。 */
    private void scheduleRankPaidAfterPayment(BranchSalesRankOrderSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        afterCommit(() -> rankRedisWriter.ifAvailable(w -> paySideEffectExecutor.execute(() -> {
            try {
                w.applyPaidOrder(snapshot);
            } catch (Exception ex) {
                log.warn("Rank write after commit failed: orderId={}", snapshot.orderId(), ex);
            }
        })));
    }

    /** 事务 commit 后在线程池中异步回退销量榜。 */
    private void scheduleRankCancelledAfterPay(BranchSalesRankOrderSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        afterCommit(() -> rankRedisWriter.ifAvailable(w -> paySideEffectExecutor.execute(() -> {
            try {
                w.applyCancelledAfterPay(snapshot);
            } catch (Exception ex) {
                log.warn("Rank cancel write after commit failed: orderId={}", snapshot.orderId(), ex);
            }
        })));
    }

    /** 订单导入等低频路径：commit 后同步查库写榜。 */
    private void notifyRankPaid(Long orderId) {
        afterCommit(() -> rankRedisWriter.ifAvailable(w -> w.applyPaidOrder(orderId)));
    }

    /** 支付成功后补写预估取餐时刻（幂等入口，供订单导入等非 pay 路径）。 */
    private void ensurePickupEstimate(Long orderId) {
        if (!shopOrderRepository.existsById(orderId)) {
            throw ApiException.notFound("订单不存在");
        }
        pickupEstimateService.applyAfterPayment(orderId);
    }

    /** 事务 commit 后异步写入预估取餐时刻，缩短 pay 主事务。 */
    private void schedulePickupEstimateAfterPayment(long orderId) {
        afterCommit(() -> {
            try {
                pickupEstimateService.applyAfterPayment(orderId);
            } catch (Exception ex) {
                log.warn("Pickup estimate after commit failed: orderId={}", orderId, ex);
            }
        });
    }

    /** 事务 commit 后在线程池中异步将购物车行标为 PAID。 */
    private void scheduleCartPaidAfterPayment(long orderId) {
        afterCommit(() -> paySideEffectExecutor.execute(() -> {
            try {
                cartPaymentSideEffectService.markPaidIfOrderInPrepQueue(orderId);
            } catch (Exception ex) {
                log.warn("Cart mark paid after commit failed: orderId={}", orderId, ex);
            }
        }));
    }

    /** 事务提交后从 Redis 制作队列出队（确认已取餐 / 支付后退单）。 */
    private void notifyPickupDequeue(Long orderId) {
        afterCommit(() -> shopOrderRepository.findByIdWithDetails(orderId).ifPresent(o -> {
            if (o.getBranch() != null) {
                pickupEstimateService.dequeueAfterStatusChange(o.getBranch().getId(), orderId);
            }
        }));
    }

    @Transactional
    public OrderDetailDto createOrder(AuthUser user, CreateOrderRequest req) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可下单");
        }
        Branch branch = branchGateService.requireOpenBranchForCustomer(req.branchId());
        ShopOrder order = new ShopOrder();
        order.setOrderNo(orderNoGenerator.next());
        order.setUserId(user.id());
        order.setBranch(branch);
        order.setStatus(OrderStatus.PENDING_PAYMENT);

        BigDecimal total = BigDecimal.ZERO;
        for (CreateOrderLineRequest lineReq : req.lines()) {
            Product p = productService.getSellableProductForBranchOrThrow(branch.getId(), lineReq.productId());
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
        order.initAmountFields(total);
        order.setPrepSecondsTotal(pickupEstimateService.calculatePrepSecondsTotal(order.getItems()));
        consumeMatchingCartLines(user, branch.getId(), req);

        productInventoryService.deductForNewPendingOrder(branch.getId(), order.getItems());
        shopOrderRepository.save(order);
        return toDetail(order, user);
    }

    @Transactional
    public OrderDetailDto createOrderFromCart(AuthUser user, Long branchId) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可下单");
        }
        Branch branch = branchGateService.requireOpenBranchForCustomer(branchId);
        List<CartItemStatus> cartStatuses = List.of(CartItemStatus.IN_CART, CartItemStatus.PENDING_PAYMENT);
        List<CartItem> rows =
                cartItemRepository.findByUserIdAndBranch_IdAndStatusInOrderByIdAsc(user.id(), branch.getId(), cartStatuses);
        if (rows.isEmpty()) {
            throw ApiException.badRequest("购物车为空");
        }
        int initialCartRowCount = rows.size();

        Set<Long> pendingOrderIds = rows.stream()
                .map(CartItem::getShopOrder)
                .filter(Objects::nonNull)
                .map(ShopOrder::getId)
                .collect(Collectors.toSet());

        Instant now = Instant.now();
        for (Long oid : pendingOrderIds) {
            ShopOrder o = shopOrderRepository.findByIdAndUserIdWithDetails(oid, user.id())
                    .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
            if (o.getStatus() == OrderStatus.PENDING_PAYMENT) {
                productInventoryService.releaseForOrderLines(o.getBranch().getId(), o.getItems());
                revertCartItemsForCancelledOrder(oid);
                o.setStatus(OrderStatus.CANCELLED);
                o.setCancelledAt(now);
                o.setCancelReason(OrderCancelReason.USER_CANCEL);
                o.setUpdatedAt(now);
                shopOrderRepository.save(o);
            } else if (OrderStatuses.isPaidLike(o.getStatus())) {
                // 购物车行未及时标为 PAID 时与用户端展示不一致：对齐后这些行将不再出现在下单候选中
                cartPaymentSideEffectService.markPaidIfOrderInPrepQueue(oid);
            } else {
                // CANCELLED / USER_CANCELLED_AFTER_PAY 等：仅解绑购物车，不再动库存（关单时已处理）
                revertCartItemsForCancelledOrder(oid);
            }
        }

        rows = cartItemRepository.findCheckoutable(user.id(), branch.getId(), cartStatuses);
        if (rows.isEmpty()) {
            if (initialCartRowCount > 0) {
                throw ApiException.conflict(
                        "没有可提交的购物车明细（可能已与历史订单同步），请返回购物车下拉刷新后再试");
            }
            throw ApiException.badRequest("购物车为空");
        }

        ShopOrder order = new ShopOrder();
        order.setOrderNo(orderNoGenerator.next());
        order.setUserId(user.id());
        order.setBranch(branch);
        order.setStatus(OrderStatus.PENDING_PAYMENT);

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem row : rows) {
            Product p = productService.getSellableProductForBranchOrThrow(branch.getId(), row.getProductId());
            List<Long> optIds = resolveCartOptionIdsForCheckout(p, row);
            CreateOrderLineRequest lineReq = new CreateOrderLineRequest(row.getProductId(), row.getQuantity(), optIds);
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
        order.initAmountFields(total);
        order.setPrepSecondsTotal(pickupEstimateService.calculatePrepSecondsTotal(order.getItems()));
        productInventoryService.deductForNewPendingOrder(branch.getId(), order.getItems());
        shopOrderRepository.save(order);

        Instant attachTime = Instant.now();
        for (CartItem row : rows) {
            row.setShopOrder(order);
            row.setStatus(CartItemStatus.PENDING_PAYMENT);
            row.setUpdatedAt(attachTime);
        }
        cartItemRepository.saveAll(rows);

        return toDetail(order, user);
    }

    /** 与 {@link CartService} 中加购时对选项 JSON 的规则一致：升序序列化后与购物车行比对。 */
    private String normalizeCartOptionIdsJson(List<Long> ids) {
        try {
            List<Long> sorted = (ids == null ? List.<Long>of() : ids.stream()
                    .sorted(Comparator.nullsLast(Long::compareTo))
                    .toList());
            return objectMapper.writeValueAsString(sorted);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("序列化购物车选项失败", e);
        }
    }

    /**
     * 「立即购买」生成订单后，抵扣购物车中同款同规格的 {@link CartItemStatus#IN_CART} 行（未关联订单部分），避免支付完成仍看到相同商品待在购物车。
     */
    private void consumeMatchingCartLines(AuthUser user, Long branchId, CreateOrderRequest req) {
        Instant now = Instant.now();
        List<CartItem> toDelete = new ArrayList<>();
        List<CartItem> toSave = new ArrayList<>();
        for (CreateOrderLineRequest lineReq : req.lines()) {
            int remaining = lineReq.quantity();
            String json = normalizeCartOptionIdsJson(lineReq.selectedOptionValueIds());
            List<CartItem> candidates =
                    cartItemRepository
                            .findByUserIdAndBranch_IdAndProductIdAndSelectedOptionValueIdsJsonAndStatusAndShopOrderIsNullOrderByIdAsc(
                                    user.id(), branchId, lineReq.productId(), json, CartItemStatus.IN_CART);
            for (CartItem c : candidates) {
                if (remaining <= 0) {
                    break;
                }
                int take = Math.min(c.getQuantity(), remaining);
                if (take == c.getQuantity()) {
                    toDelete.add(c);
                } else {
                    c.setQuantity(c.getQuantity() - take);
                    c.setUpdatedAt(now);
                    toSave.add(c);
                }
                remaining -= take;
            }
        }
        if (!toDelete.isEmpty()) {
            cartItemRepository.deleteAll(toDelete);
        }
        if (!toSave.isEmpty()) {
            cartItemRepository.saveAll(toSave);
        }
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
        List<ShopOrder> paid = shopOrderRepository.findByUserIdAndStatusInAndPaidAtRange(
                user.id(),
                List.of(OrderStatus.PREPARING, OrderStatus.PICKED_UP, OrderStatus.PAID),
                start,
                end);
        List<Integer> days = paid.stream()
                .map(o -> o.getPaidAt().atZone(DISPLAY_ZONE).toLocalDate().getDayOfMonth())
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
        return new TeaCalendarDto(requested.getYear(), requested.getMonthValue(), days);
    }

    public PageResponse<OrderDetailDto> listForAdminHq(AuthUser viewer, Long branchFilter, int page, int size) {
        if (!AdminRoles.isHeadquarters(viewer.role())) {
            throw ApiException.forbidden("无权限");
        }
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ShopOrder> result =
                branchFilter == null
                        ? shopOrderRepository.findAllByOrderByCreatedAtDesc(pr)
                        : shopOrderRepository.findAllByBranch_IdOrderByCreatedAtDesc(branchFilter, pr);
        return mapPage(result);
    }

    public PageResponse<OrderDetailDto> listOrdersForBranchAdmin(AuthUser viewer, int page, int size) {
        if (!AdminRoles.isBranch(viewer.role()) || viewer.branchId() == null) {
            throw ApiException.forbidden("无权限");
        }
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ShopOrder> result =
                shopOrderRepository.findAllByBranch_IdOrderByCreatedAtDesc(viewer.branchId(), pr);
        return mapPage(result);
    }
    public OrderDetailDto getOrder(AuthUser viewer, Long orderId) {
        ShopOrder order = shopOrderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("订单不存在"));
        if (AdminRoles.isHeadquarters(viewer.role())) {
            return toDetail(order, viewer);
        }
        if (AdminRoles.isBranch(viewer.role())) {
            Long bound = viewer.branchId();
            if (bound == null || !bound.equals(order.getBranch().getId())) {
                throw ApiException.forbidden("无权限");
            }
            return toDetail(order, viewer);
        }
        if (viewer.role() == Role.CUSTOMER) {
            if (!order.getUserId().equals(viewer.id())) {
                throw ApiException.forbidden("不可查看他人订单");
            }
            return toDetail(order, viewer);
        }
        throw ApiException.forbidden("无权限");
    }

    /** 待支付订单切换优惠券时的金额预览（不写库）。 */
    public OrderCouponPreviewDto previewCoupon(AuthUser user, Long orderId, Long userCouponId) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可预览优惠券");
        }
        ShopOrder order = shopOrderRepository.findByIdAndUserIdWithDetails(orderId, user.id())
                .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
        return orderCouponService.preview(order, user.id(), userCouponId);
    }

    @Transactional
    public PayResultDto pay(AuthUser user, Long orderId) {
        return payCore(user, orderId, null);
    }

    @Transactional
    public PayResultDto pay(AuthUser user, Long orderId, Long userCouponId) {
        return payCore(user, orderId, userCouponId);
    }

    @Transactional
    public PayResultDto payCore(AuthUser user, Long orderId, Long userCouponId) {
        if (userCouponId != null) {
            return couponSettlementMetrics.recordPayTransaction(() -> doPayCore(user, orderId, userCouponId));
        }
        return doPayCore(user, orderId, userCouponId);
    }

    private PayResultDto doPayCore(AuthUser user, Long orderId, Long userCouponId) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可支付");
        }
        ShopOrder order = shopOrderRepository.findByIdAndUserIdWithDetails(orderId, user.id())
                .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));

        //判断是否把订单放入队列了
        if (OrderStatuses.isInPrepQueue(order.getStatus())) {
            scheduleCartPaidAfterPayment(orderId);
            schedulePickupEstimateAfterPayment(orderId);
            return new PayResultDto(order.getId(), order.getOrderNo(), order.getStatus().name(), true);
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("订单状态不可支付");
        }

        // 服务端重算券后实付，不信任客户端金额
        OrderCouponService.CouponPricing pricing = orderCouponService.resolveForPay(order, user.id(), userCouponId);
        int earned = pointsFromOrderTotal(pricing.payableAmount());
        Instant now = Instant.now();

        // 先条件更新订单状态与金额快照，成功后再核销券，避免幂等返回时券已核销但订单未带券
        int rows = shopOrderRepository.markPreparingWithPricingIfStillPending(
                orderId,
                user.id(),
                OrderStatus.PENDING_PAYMENT,
                OrderStatus.PREPARING,
                now,
                now,
                pricing.subtotalAmount(),
                pricing.couponDiscount(),
                pricing.payableAmount(),
                pricing.selectedUserCouponId()
        );
        if (rows == 0) {
            ShopOrder fresh = shopOrderRepository.findByIdAndUserIdWithDetails(orderId, user.id())
                    .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
            if (OrderStatuses.isInPrepQueue(fresh.getStatus())) {
                scheduleCartPaidAfterPayment(orderId);
                schedulePickupEstimateAfterPayment(orderId);
                return new PayResultDto(fresh.getId(), fresh.getOrderNo(), fresh.getStatus().name(), true);
            }
            throw ApiException.conflict("订单状态不可支付");
        }
        if (pricing.selectedUserCouponId() != null) {
            couponSettlementMetrics.incrementPayWithCoupon();
            orderCouponService.redeemForPay(pricing.selectedUserCouponId(), user.id(), orderId);
        }

        scheduleCartPaidAfterPayment(orderId);

        //算积分
        adjustUserPointsOrThrow(order.getUserId(), earned, order.getOrderNo());

        //取餐预估时间
        schedulePickupEstimateAfterPayment(orderId);

        //销量排行榜
        scheduleRankPaidAfterPayment(new BranchSalesRankOrderSnapshot(
                order.getId(),
                now,
                order.getBranch().getId(),
                pricing.payableAmount(),
                false));
        return new PayResultDto(order.getId(), order.getOrderNo(), OrderStatus.PREPARING.name(), false);
    }

    /**
     * 网点或总部确认已取餐：{@code PREPARING → PICKED_UP}，写入 {@code picked_up_at} 并出队。
     * 已 {@code PICKED_UP} 时幂等返回详情。
     */
    @Transactional
    public OrderDetailDto markPickedUp(AuthUser viewer, Long orderId) {
        if (!AdminRoles.isHeadquarters(viewer.role())
                && (!AdminRoles.isBranch(viewer.role()) || viewer.branchId() == null)) {
            throw ApiException.forbidden("无权限");
        }
        ShopOrder existing = shopOrderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> ApiException.notFound("订单不存在"));
        if (existing.getStatus() == OrderStatus.PICKED_UP) {
            return toDetail(existing, viewer);
        }
        Long branchId = existing.getBranch().getId();
        if (AdminRoles.isBranch(viewer.role()) && !viewer.branchId().equals(branchId)) {
            throw ApiException.forbidden("无权限");
        }
        Instant now = Instant.now();
        int rows = shopOrderRepository.markPickedUpIfPreparing(
                orderId,
                branchId,
                OrderStatus.PICKED_UP,
                OrderStatus.PREPARING,
                now
        );
        if (rows == 0) {
            throw ApiException.conflict("订单非制作中，无法确认取餐");
        }
        notifyPickupDequeue(orderId);
        return getOrder(viewer, orderId);
    }

    /**
     * 批量自动取餐：将预估取餐时间已超时但仍未取餐的订单自动标记为已取餐。
     * <p>
     * 执行流程：
     * 1. 计算截止时间（当前时间 - 宽限期）
     * 2. 分页查询满足条件的订单（PREPARING 状态且 estimatedPickupAt 已超时）
     * 3. 逐个执行条件更新（复用 markPickedUpIfPreparing 保证幂等性）
     * 4. 事务提交后从 Redis 制作队列出队
     * 5. 记录执行日志
     *
     * @param gracePeriod 超时宽限期（默认 5 分钟）
     * @return 本次实际更新的订单数（已由其他操作标记为 PICKED_UP 的订单不计入）
     */
    @Transactional
    public int autoPickupExpiredOrders(Duration gracePeriod) {
        Instant cutoffTime = Instant.now().minus(gracePeriod);

        List<BranchOrderIdDto> orders = shopOrderRepository.findAutoPickupableOrderIds(
                cutoffTime,
                PageRequest.of(0, pickupQueueProperties.getAutoPickupBatchSize())
        );

        if (orders.isEmpty()) {
            return 0;
        }

        Instant now = Instant.now();
        int updatedCount = 0;

        for (BranchOrderIdDto orderInfo : orders) {
            int rows = shopOrderRepository.markPickedUpIfPreparing(
                    orderInfo.orderId(),
                    orderInfo.branchId(),
                    OrderStatus.PICKED_UP,
                    OrderStatus.PREPARING,
                    now
            );
            if (rows > 0) {
                notifyPickupDequeue(orderInfo.orderId());
                updatedCount++;
            }
        }

        log.info("Auto-pickup executed: {} orders queried, {} actually updated",
                orders.size(), updatedCount);

        return updatedCount;
    }

    /**
     * 支付完成后，在配置的短时窗口内由用户主动退单；超时则不可调用成功。
     */
    @Transactional
    public OrderDetailDto cancelPaidOrderWithinWindow(AuthUser user, Long orderId) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可退单");
        }
        ShopOrder order = shopOrderRepository.findByIdAndUserIdWithDetails(orderId, user.id())
                .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
        if (order.getStatus() == OrderStatus.USER_CANCELLED_AFTER_PAY) {
            return toDetail(order, user);
        }
        if (order.getStatus() == OrderStatus.PICKED_UP) {
            throw ApiException.conflict("已取餐订单不可退单");
        }
        if (!OrderStatuses.isInPrepQueue(order.getStatus())) {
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
        List<OrderItem> lines = order.getItems().stream().toList();
        // 按支付时落库的实付金额对称扣回积分
        int earned = pointsFromOrderTotal(
                order.getPayableAmount() != null ? order.getPayableAmount() : order.getTotalAmount());
        int rows = shopOrderRepository.markUserCancelledAfterPayIfStillInPrepQueue(
                orderId,
                user.id(),
                OrderStatus.PREPARING,
                OrderStatus.USER_CANCELLED_AFTER_PAY,
                now,
                OrderCancelReason.USER_PAY_WINDOW,
                now
        );
        if (rows == 0) {
            ShopOrder fresh = shopOrderRepository.findByIdAndUserIdWithDetails(orderId, user.id())
                    .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
            if (fresh.getStatus() == OrderStatus.USER_CANCELLED_AFTER_PAY) {
                return toDetail(fresh, user);
            }
            throw ApiException.conflict("当前订单状态不可退单");
        }
        adjustUserPointsOrThrow(order.getUserId(), -earned, order.getOrderNo());
        orderCouponService.restoreOnCancel(order);
        productInventoryService.releaseForOrderLines(order.getBranch().getId(), lines);
        revertCartItemsForCancelledOrder(orderId);
        revertPaidCartItemsAfterUserCancelledPaidOrder(orderId);
        scheduleRankCancelledAfterPay(new BranchSalesRankOrderSnapshot(
                order.getId(),
                order.getPaidAt(),
                order.getBranch().getId(),
                order.getPayableAmount() != null ? order.getPayableAmount() : order.getTotalAmount(),
                false));
        notifyPickupDequeue(orderId);
        ShopOrder result = shopOrderRepository.findByIdAndUserIdWithDetails(orderId, user.id())
                .orElseThrow(() -> ApiException.forbidden("不可操作他人订单"));
        return toDetail(result, user);
    }

    /**
     * 与待支付超时关单使用相同截止时间规则，供定时任务与日更前置编排复用。
     */
    @Transactional
    public void cancelStalePendingPaymentOrdersDueNow() {
        Instant deadline = Instant.now().minus(orderProperties.getPendingPaymentTimeout());
        cancelPendingPaymentOrdersCreatedBefore(deadline);
    }

    /**
     * 将创建时间早于 {@code createdBefore} 的待支付订单置为已取消（供定时任务调用）。
     */
    @Transactional
    public void cancelPendingPaymentOrdersCreatedBefore(Instant createdBefore) {
        List<ShopOrder> stale = shopOrderRepository.findAllByStatusAndCreatedAtBeforeWithDetails(
                OrderStatus.PENDING_PAYMENT, createdBefore);
        if (stale.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (ShopOrder order : stale) {
            productInventoryService.releaseForOrderLines(order.getBranch().getId(), order.getItems());
            revertCartItemsForCancelledOrder(order.getId());
            order.setStatus(OrderStatus.CANCELLED);
            order.setCancelledAt(now);
            order.setCancelReason(OrderCancelReason.TIMEOUT_CLOSE);
            order.setUpdatedAt(now);
        }
        shopOrderRepository.saveAll(stale);
    }

    private List<Long> parseCartOptionIds(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            List<Long> ids = objectMapper.readValue(json, new TypeReference<List<Long>>() {});
            return ids == null ? List.of() : ids;
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("购物车选项数据无效");
        }
    }

    /**
     * 供购物车改数量等路径复用：校验/修复购物车行上的规格选项 ID（可能写回 {@link CartItem}）。
     */
    public List<Long> resolveAndRepairCartOptionIds(Product p, CartItem row) {
        return resolveCartOptionIdsForCheckout(p, row);
    }

    /**
     * 下单前解析购物车规格：ID 仍有效则直接用；若管理端重建规格导致 ID 失效，则按
     * {@code optionsLabelSnapshot}（如「甜度：七分糖 · 冰量：少冰」）按栏名+文案重匹配并写回购物车。
     */
    private List<Long> resolveCartOptionIdsForCheckout(Product p, CartItem row) {
        List<Long> optIds = parseCartOptionIds(row.getSelectedOptionValueIdsJson());
        if (optionsMatchProduct(p, optIds)) {
            return optIds;
        }
        List<Long> rematched = rematchOptionIdsFromLabelSnapshot(p, row.getOptionsLabelSnapshot());
        if (rematched != null && optionsMatchProduct(p, rematched)) {
            String json = normalizeCartOptionIdsJson(rematched);
            row.setSelectedOptionValueIdsJson(json);
            row.setUpdatedAt(Instant.now());
            return rematched;
        }
        throw ApiException.badRequest(
                "「" + p.getName() + "」规格已变更，请删除后重新选择规格再下单");
    }

    private boolean optionsMatchProduct(Product p, List<Long> optIds) {
        try {
            buildOptionsSnapshot(p, new CreateOrderLineRequest(p.getId(), 1, optIds));
            return true;
        } catch (ApiException ex) {
            return false;
        }
    }

    /**
     * 将「甜度：七分糖 · 冰量：少冰」解析为当前商品对应选项 ID 列表；无法完整匹配时返回 null。
     */
    private List<Long> rematchOptionIdsFromLabelSnapshot(Product p, String labelSnapshot) {
        if (labelSnapshot == null || labelSnapshot.isBlank()) {
            return null;
        }
        List<ProductOptionGroup> groups = p.getOptionGroups();
        if (groups.isEmpty()) {
            return List.of();
        }
        Map<String, String> labelByGroupName = new HashMap<>();
        for (String part : labelSnapshot.split(" · ")) {
            String token = part == null ? "" : part.trim();
            if (token.isEmpty()) {
                continue;
            }
            int sep = token.indexOf('：');
            if (sep < 0) {
                sep = token.indexOf(':');
            }
            if (sep <= 0 || sep >= token.length() - 1) {
                continue;
            }
            labelByGroupName.put(token.substring(0, sep).trim(), token.substring(sep + 1).trim());
        }
        List<Long> ids = new ArrayList<>(groups.size());
        for (ProductOptionGroup g : groups) {
            String want = labelByGroupName.get(g.getName());
            if (want == null || want.isBlank()) {
                return null;
            }
            ProductOptionValue matched = null;
            for (ProductOptionValue v : g.getValues()) {
                if (want.equals(v.getLabel())) {
                    matched = v;
                    break;
                }
            }
            if (matched == null) {
                return null;
            }
            ids.add(matched.getId());
        }
        return ids;
    }

    /** 已支付订单被用户限时退单后，恢复购物车行为 PAID 的行 */
    private void revertPaidCartItemsAfterUserCancelledPaidOrder(Long orderId) {
        Instant now = Instant.now();
        cartItemRepository.unlinkPaidCartItemsBackToCart(orderId, CartItemStatus.IN_CART, CartItemStatus.PAID, now);
    }

    private void revertCartItemsForCancelledOrder(Long orderId) {
        Instant now = Instant.now();
        cartItemRepository.unlinkNonPaidCartItemsFromOrder(orderId, CartItemStatus.IN_CART, CartItemStatus.PAID, now);
    }

    /**
     * 校验顾客提交的选项 ID：无规格栏则不得提交选项；有规格栏则每组恰好一项且均属该商品。
     * 返回订单行快照 JSON（{@link com.milktea.web.dto.OptionSnapshotEntry} 数组），无规格时返回 {@code null}。
     */
    private String buildOptionsSnapshot(Product p, CreateOrderLineRequest lineReq) {
        return buildOptionsSnapshot(p, lineReq, null);
    }

    /**
     * @param preloadedOptionValues 非 null 时使用（导入预加载），为 null 时走仓储查询（普通下单）。
     */
    private String buildOptionsSnapshot(
            Product p,
            CreateOrderLineRequest lineReq,
            Map<Long, ProductOptionValue> preloadedOptionValues
    ) {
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

        List<ProductOptionValue> resolved;
        if (preloadedOptionValues == null) {
            resolved = submitted.isEmpty()
                    ? List.of()
                    : productOptionValueRepository.findAllByIdsWithGraph(submitted);
            if (resolved.size() != submitted.size()) {
                throw ApiException.badRequest("包含无效的选项");
            }
        } else {
            resolved = new ArrayList<>(submitted.size());
            for (Long sid : submitted) {
                ProductOptionValue v = preloadedOptionValues.get(sid);
                if (v == null) {
                    throw ApiException.badRequest("包含无效的选项");
                }
                resolved.add(v);
            }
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

    /** 顾客端/管理端展示用：填充预估取餐时刻、券后金额及待支付默认可用券。 */
    private OrderDetailDto toDetail(ShopOrder o, AuthUser viewer) {
        Hibernate.initialize(o.getItems());
        if (o.getBranch() != null) {
            Hibernate.initialize(o.getBranch());
        }
        var items = o.getItems().stream()
                .map(this::toItemDto)
                .toList();
        String paidAt = o.getPaidAt() != null ? formatInstant(o.getPaidAt()) : null;
        Instant now = Instant.now();
        Duration cancelWindow = orderProperties.getCancelAfterPayWindow();
        boolean canCancelAfterPay = false;
        String refundableUntil = null;
        if (OrderStatuses.isInPrepQueue(o.getStatus()) && o.getPaidAt() != null) {
            Instant until = o.getPaidAt().plus(cancelWindow);
            refundableUntil = formatInstant(until);
            canCancelAfterPay = now.isBefore(until);
        }
        String estimatedPickupAt =
                o.getEstimatedPickupAt() != null ? formatInstant(o.getEstimatedPickupAt()) : null;
        String pickedUpAt = o.getPickedUpAt() != null ? formatInstant(o.getPickedUpAt()) : null;
        Integer estimatedWaitMinutes = null;
        if (OrderStatuses.isInPrepQueue(o.getStatus()) && o.getEstimatedPickupAt() != null) {
            long seconds = Duration.between(now, o.getEstimatedPickupAt()).getSeconds();
            estimatedWaitMinutes = seconds > 0 ? (int) Math.ceil(seconds / 60.0) : 0;
        }
        String cancelledAt = o.getCancelledAt() != null ? formatInstant(o.getCancelledAt()) : null;
        String cancelReason = o.getCancelReason() != null ? o.getCancelReason().name() : null;
        Long branchId = o.getBranch() != null ? o.getBranch().getId() : null;
        String branchName = o.getBranch() != null ? o.getBranch().getName() : null;

        CouponDisplay coupon = resolveCouponDisplay(o, viewer);

        return new OrderDetailDto(
                o.getId(),
                o.getOrderNo(),
                o.getUserId(),
                o.getStatus().name(),
                coupon.payableAmount(),
                formatInstant(o.getCreatedAt()),
                formatInstant(o.getUpdatedAt()),
                paidAt,
                canCancelAfterPay,
                refundableUntil,
                cancelledAt,
                cancelReason,
                branchId,
                branchName,
                estimatedPickupAt,
                pickedUpAt,
                o.getPrepSecondsTotal(),
                estimatedWaitMinutes,
                items,
                coupon.subtotalAmount(),
                coupon.couponDiscount(),
                coupon.payableAmount(),
                coupon.selectedUserCouponId(),
                coupon.selectedCouponTitle(),
                coupon.availableCoupons()
        );
    }

    private record CouponDisplay(
            BigDecimal subtotalAmount,
            BigDecimal couponDiscount,
            BigDecimal payableAmount,
            Long selectedUserCouponId,
            String selectedCouponTitle,
            List<OrderCouponOptionDto> availableCoupons
    ) {
    }

    /**
     * 待支付 + 顾客本人：每次 GET 重算默认最优券（Q1 不记住手动选择）。
     * 已支付及其他角色：读订单落库快照。
     */
    private CouponDisplay resolveCouponDisplay(ShopOrder o, AuthUser viewer) {
        BigDecimal subtotal = orderCouponService.resolveSubtotal(o);
        if (o.getStatus() == OrderStatus.PENDING_PAYMENT
                && viewer != null
                && viewer.role() == Role.CUSTOMER
                && o.getUserId().equals(viewer.id())) {
            List<UserCoupon> eligible = orderCouponService.listEligible(viewer.id(), subtotal);
            UserCoupon best = orderCouponService.pickBest(eligible);
            OrderCouponService.CouponPricing pricing = orderCouponService.computePricing(subtotal, best);
            String title = best != null ? couponTitle(best) : null;
            return new CouponDisplay(
                    pricing.subtotalAmount(),
                    pricing.couponDiscount(),
                    pricing.payableAmount(),
                    pricing.selectedUserCouponId(),
                    title,
                    orderCouponService.toOptionDtos(eligible)
            );
        }
        OrderCouponService.CouponPricing snapshot = orderCouponService.pricingFromSnapshot(o);
        String title = snapshot.selectedUserCouponId() != null
                ? orderCouponService.resolveCouponTitleForOrder(o)
                : null;
        return new CouponDisplay(
                snapshot.subtotalAmount(),
                snapshot.couponDiscount(),
                snapshot.payableAmount(),
                snapshot.selectedUserCouponId(),
                title,
                List.of()
        );
    }

    private static String couponTitle(UserCoupon uc) {
        return uc.getCoupon() != null ? uc.getCoupon().getTitle() : "优惠券";
    }

    private OrderDetailDto toDetail(ShopOrder o) {
        return toDetail(o, null);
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

    /**
     * 管理端「导入订单」所用 .xlsx 模板（首行表头 + 示例行）。
     */
    public byte[] buildImportTemplateXlsx() {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet("orders");
            String[][] rows = {
                    {"order_group", "username", "status", "product_id", "quantity", "option_value_ids", "paid_at", "cancelled_at"},
                    {"", "顾客登录账号", "PENDING_PAYMENT", "1", "1", "", "", ""},
                    {"group-a", "顾客登录账号", "PENDING_PAYMENT", "1", "1", "", "", ""},
                    {"group-a", "顾客登录账号", "PENDING_PAYMENT", "1", "2", "", "", ""},
                    {"", "顾客登录账号", "PAID", "1", "1", "", "2024-06-01 12:00:00", ""}
            };
            for (int r = 0; r < rows.length; r++) {
                Row row = sh.createRow(r);
                for (int c = 0; c < rows[r].length; c++) {
                    row.createCell(c).setCellValue(rows[r][c]);
                }
            }
            wb.write(bos);
            return bos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("生成模板失败", e);
        }
    }

    /**
     * 管理端导入订单：支持 .xlsx 与 CSV（UTF-8）；模式 A（真实可售商品），按 username 关联顾客；
     * 同一 {@code order_group} 多行为一单，留空则每行独立一单。预加载用户/商品，按批提交事务；单批失败则对该批逐单重试以归因错误行。
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public OrderImportResultDto importOrdersFromSpreadsheetForAdmin(InputStream in, String originalFilename) {
        return importOrdersFromSpreadsheetForAdmin(in, originalFilename, null);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public OrderImportResultDto importOrdersFromSpreadsheetForAdmin(
            InputStream in,
            String originalFilename,
            OrderImportProgressCallback progress
    ) {
        try {
            BufferedInputStream bin = new BufferedInputStream(in);
            boolean xlsx = isXlsxFilename(originalFilename);
            if (!xlsx) {
                bin.mark(8);
                xlsx = isZipLeadingBytes(bin);
                bin.reset();
            }
            if (xlsx) {
                return importOrdersFromXlsxEasyExcel(bin, progress);
            }
            byte[] raw = bin.readAllBytes();
            List<List<String>> table = parseCsvBytesToTable(raw);
            return importOrdersFromTable(table, progress);
        } catch (IOException e) {
            throw ApiException.badRequest("读取文件失败");
        }
    }

    private static boolean isXlsxFilename(String originalFilename) {
        return originalFilename != null && originalFilename.toLowerCase(Locale.ROOT).endsWith(".xlsx");
    }

    /**
     * .xlsx 为 ZIP 包，文件头为 PK。用于无扩展名时嗅探，与旧逻辑一致。
     */
    private static boolean isZipLeadingBytes(BufferedInputStream bin) throws IOException {
        bin.mark(4);
        byte[] sig = new byte[4];
        int n = bin.read(sig);
        bin.reset();
        if (n < 4) {
            return false;
        }
        return sig[0] == 'P' && sig[1] == 'K';
    }

    /**
     * 使用 EasyExcel 事件模型流式读取首张工作表，避免整表载入 XSSFWorkbook DOM。
     */
    private OrderImportResultDto importOrdersFromXlsxEasyExcel(InputStream in, OrderImportProgressCallback progress) {
        List<ImportCsvRow> rows = new ArrayList<>();
        AnalysisEventListener<Map<Integer, String>> listener = new AnalysisEventListener<>() {
            private ImportSheetColumns cols;

            @Override
            public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
                List<String> headerCells = mapIntegerStringToCellList(headMap);
                if (headerCells.stream().allMatch(String::isBlank)) {
                    throw ApiException.badRequest("Excel 表头无效");
                }
                LinkedHashMap<String, Integer> headerIndex = parseImportHeaderRow(headerCells);
                cols = ImportSheetColumns.fromHeader(headerIndex);
            }

            @Override
            public void invoke(Map<Integer, String> data, AnalysisContext context) {
                if (cols == null) {
                    throw ApiException.badRequest("Excel 缺少表头");
                }
                int lineNum = context.readRowHolder().getRowIndex() + 1;
                int dataMaxCol = data.keySet().stream().mapToInt(Integer::intValue).max().orElse(-1);
                int spanEnd = Math.max(cols.maxCol(), dataMaxCol);
                if (spanEnd < 0) {
                    return;
                }
                List<String> cells = new ArrayList<>(spanEnd + 1);
                for (int c = 0; c <= spanEnd; c++) {
                    String v = data.get(c);
                    cells.add(v == null ? "" : v.trim());
                }
                while (!cells.isEmpty() && cells.get(cells.size() - 1).isBlank()) {
                    cells.remove(cells.size() - 1);
                }
                // 右侧可选列为空时不能只裁剪到「末列有字」，否则 size < maxCol+1 会与 CSV 填充逻辑不一致并误报列数不足
                while (cells.size() < cols.maxCol() + 1) {
                    cells.add("");
                }
                if (cells.isEmpty() || cells.stream().allMatch(String::isBlank)) {
                    return;
                }
                rows.add(parseImportDataRow(cols, lineNum, cells));
                if (rows.size() > orderProperties.getImportMaxRows()) {
                    throw ApiException.badRequest("数据行超过上限 " + orderProperties.getImportMaxRows());
                }
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext context) {
                if (cols == null) {
                    throw ApiException.badRequest("Excel 无有效内容");
                }
            }
        };
        try {
            EasyExcel.read(in)
                    .registerReadListener(listener)
                    .sheet()
                    .doRead();
        } catch (ApiException ex) {
            throw ex;
        } catch (ExcelAnalysisException e) {
            rethrowIfCauseIsApiException(e);
            throw ApiException.badRequest("无法解析 Excel，请确认是否为 .xlsx 格式");
        } catch (RuntimeException e) {
            rethrowIfCauseIsApiException(e);
            throw e;
        }
        return finishImportFromParsedRows(rows, progress);
    }

    private static void rethrowIfCauseIsApiException(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ApiException ex) {
                throw ex;
            }
        }
    }

    private static List<String> mapIntegerStringToCellList(Map<Integer, String> map) {
        if (map == null || map.isEmpty()) {
            return new ArrayList<>();
        }
        int max = map.keySet().stream().mapToInt(Integer::intValue).max().orElse(-1);
        List<String> list = new ArrayList<>(max + 1);
        for (int i = 0; i <= max; i++) {
            String v = map.get(i);
            list.add(v == null ? "" : v);
        }
        return list;
    }

    private List<List<String>> parseCsvBytesToTable(byte[] raw) {
        if (raw.length >= 3 && (raw[0] & 0xFF) == 0xEF && (raw[1] & 0xFF) == 0xBB && (raw[2] & 0xFF) == 0xBF) {
            raw = Arrays.copyOfRange(raw, 3, raw.length);
        }
        List<List<String>> table = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(raw), StandardCharsets.UTF_8))) {
            String ln;
            while ((ln = br.readLine()) != null) {
                if (!ln.isBlank()) {
                    table.add(parseCsvLine(ln));
                }
            }
        } catch (IOException e) {
            throw ApiException.badRequest("解析 CSV 失败");
        }
        if (table.isEmpty()) {
            throw ApiException.badRequest("CSV 无有效内容");
        }
        normalizeTableRowWidths(table);
        return table;
    }

    private static void normalizeTableRowWidths(List<List<String>> table) {
        int w = table.stream().mapToInt(List::size).max().orElse(0);
        for (List<String> row : table) {
            while (row.size() < w) {
                row.add("");
            }
        }
    }

    private OrderImportResultDto importOrdersFromTable(List<List<String>> table, OrderImportProgressCallback progress) {
        LinkedHashMap<String, Integer> headerIndex = parseImportHeaderRow(table.get(0));
        ImportSheetColumns cols = ImportSheetColumns.fromHeader(headerIndex);
        List<ImportCsvRow> rows = new ArrayList<>();
        for (int i = 1; i < table.size(); i++) {
            int lineNum = i + 1;
            rows.add(parseImportDataRow(cols, lineNum, table.get(i)));
        }
        return finishImportFromParsedRows(rows, progress);
    }

    private ImportPrefetchContext prefetchImportEntities(List<ImportCsvRow> rows) {
        return readOnlyPrefetchTemplate.execute(status -> {
            Set<String> usernames = rows.stream().map(r -> r.username().trim()).collect(Collectors.toSet());
            Set<Long> productIds = rows.stream().map(ImportCsvRow::productId).collect(Collectors.toSet());
            Set<Long> optionIds = new HashSet<>();
            for (ImportCsvRow r : rows) {
                optionIds.addAll(parseImportOptionIds(r.optionValueIdsRaw()));
            }

            Map<String, User> usersByUsername = usernames.isEmpty()
                    ? Map.of()
                    : userRepository.findByUsernameIn(usernames).stream()
                            .collect(Collectors.toMap(User::getUsername, u -> u, (a, b) -> a));

            Map<Long, Product> productsById = productIds.isEmpty()
                    ? new HashMap<>()
                    : productRepository.findByIdInAndDeletedFalseAndShelfStatus(productIds, ProductShelfStatus.ON_SHELF)
                            .stream()
                            .collect(Collectors.toMap(Product::getId, p -> p));

            Map<Long, ProductOptionValue> optionById = new HashMap<>();
            if (!optionIds.isEmpty()) {
                for (ProductOptionValue v : productOptionValueRepository.findAllByIdsWithGraph(optionIds)) {
                    optionById.put(v.getId(), v);
                }
            }

            for (Product p : productsById.values()) {
                Hibernate.initialize(p.getOptionGroups());
                for (ProductOptionGroup g : p.getOptionGroups()) {
                    Hibernate.initialize(g.getValues());
                }
            }

            return new ImportPrefetchContext(usersByUsername, productsById, optionById);
        });
    }

    private OrderImportResultDto finishImportFromParsedRows(List<ImportCsvRow> rows, OrderImportProgressCallback progress) {
        if (rows.size() > orderProperties.getImportMaxRows()) {
            throw ApiException.badRequest("数据行超过上限 " + orderProperties.getImportMaxRows());
        }

        Map<String, List<ImportCsvRow>> groups = new LinkedHashMap<>();
        for (ImportCsvRow row : rows) {
            String gk = row.orderGroup().isBlank() ? "__row_" + row.lineNumber() : row.orderGroup().trim();
            groups.computeIfAbsent(gk, k -> new ArrayList<>()).add(row);
        }
        for (List<ImportCsvRow> g : groups.values()) {
            g.sort(Comparator.comparingInt(ImportCsvRow::lineNumber));
        }

        List<List<ImportCsvRow>> groupList = new ArrayList<>(groups.values());
        int totalGroups = groupList.size();
        if (progress != null) {
            progress.onTotalsKnown(totalGroups);
        }

        ImportPrefetchContext ctx = prefetchImportEntities(rows);

        List<OrderImportErrorDto> errors = new ArrayList<>();
        int success = 0;
        int batchSize = Math.max(1, orderProperties.getImportBatchSize());
        int cumulativeHandled = 0;

        for (int i = 0; i < groupList.size(); i += batchSize) {
            int end = Math.min(i + batchSize, groupList.size());
            List<List<ImportCsvRow>> chunk = new ArrayList<>(groupList.subList(i, end));
            try {
                importBatchTxTemplate.executeWithoutResult(status -> {
                    for (List<ImportCsvRow> group : chunk) {
                        ensureGroupFieldConsistency(group);
                        persistImportedOrderGroup(group, ctx);
                    }
                });
                success += chunk.size();
            } catch (RuntimeException batchEx) {
                for (List<ImportCsvRow> group : chunk) {
                    int firstRow = group.get(0).lineNumber();
                    try {
                        ensureGroupFieldConsistency(group);
                        transactionTemplate.executeWithoutResult(status -> persistImportedOrderGroup(group, ctx));
                        success++;
                    } catch (ApiException ex) {
                        errors.add(new OrderImportErrorDto(firstRow, ex.getMessage()));
                    } catch (RuntimeException ex) {
                        String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                        errors.add(new OrderImportErrorDto(firstRow, msg));
                    }
                    cumulativeHandled++;
                    if (progress != null) {
                        progress.onProgress(cumulativeHandled, totalGroups);
                    }
                }
                continue;
            }
            cumulativeHandled += chunk.size();
            if (progress != null) {
                progress.onProgress(cumulativeHandled, totalGroups);
            }
        }

        String completedAt = DISPLAY_TIME.format(Instant.now());
        return new OrderImportResultDto(success, errors.size(), errors, completedAt);
    }

    private static ImportCsvRow parseImportDataRow(ImportSheetColumns cols, int lineNum, List<String> cells) {
        List<String> row = new ArrayList<>(cells);
        if (row.size() <= cols.maxCol()) {
            throw ApiException.badRequest("第 " + lineNum + " 行列数不足（至少 " + (cols.maxCol() + 1) + " 列）");
        }
        String orderGroup = cols.iOrderGroup() < 0 ? "" : row.get(cols.iOrderGroup());
        String username = row.get(cols.iUsername()).trim();
        String statusRaw = row.get(cols.iStatus()).trim();
        String productIdStr = row.get(cols.iProductId()).trim();
        String qtyStr = row.get(cols.iQty()).trim();
        String opts = cols.iOpts() < 0 ? "" : row.get(cols.iOpts());
        String paidRaw = cols.iPaid() < 0 ? "" : row.get(cols.iPaid());
        String cancelledRaw = cols.iCancelled() < 0 ? "" : row.get(cols.iCancelled());
        if (username.isEmpty() || statusRaw.isEmpty() || productIdStr.isEmpty() || qtyStr.isEmpty()) {
            throw ApiException.badRequest("第 " + lineNum + " 行：username、status、product_id、quantity 不能为空");
        }
        long productId;
        try {
            productId = Long.parseLong(productIdStr);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("第 " + lineNum + " 行：product_id 无效");
        }
        int quantity;
        try {
            quantity = Integer.parseInt(qtyStr);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("第 " + lineNum + " 行：quantity 无效");
        }
        if (quantity < 1 || quantity > 99) {
            throw ApiException.badRequest("第 " + lineNum + " 行：quantity 须在 1～99");
        }
        return new ImportCsvRow(lineNum, orderGroup, username, statusRaw, productId, quantity, opts, paidRaw, cancelledRaw);
    }

    private record ImportSheetColumns(
            int iOrderGroup,
            int iUsername,
            int iStatus,
            int iProductId,
            int iQty,
            int iOpts,
            int iPaid,
            int iCancelled,
            int maxCol
    ) {
        private static ImportSheetColumns fromHeader(LinkedHashMap<String, Integer> headerIndex) {
            return new ImportSheetColumns(
                    optionalCol(headerIndex, "order_group"),
                    requireCol(headerIndex, "username"),
                    requireCol(headerIndex, "status"),
                    requireCol(headerIndex, "product_id"),
                    requireCol(headerIndex, "quantity"),
                    optionalCol(headerIndex, "option_value_ids"),
                    optionalCol(headerIndex, "paid_at"),
                    optionalCol(headerIndex, "cancelled_at"),
                    headerIndex.values().stream().mapToInt(Integer::intValue).max().orElse(0)
            );
        }
    }

    private void ensureGroupFieldConsistency(List<ImportCsvRow> lines) {
        ImportCsvRow a = lines.get(0);
        for (ImportCsvRow r : lines) {
            if (!a.username().equals(r.username())) {
                throw ApiException.badRequest("同一 order_group 内 username 须一致（首行 " + a.lineNumber() + "）");
            }
            if (!a.statusRaw().equals(r.statusRaw())) {
                throw ApiException.badRequest("同一 order_group 内 status 须一致（首行 " + a.lineNumber() + "）");
            }
            if (!a.paidAtRaw().equals(r.paidAtRaw())) {
                throw ApiException.badRequest("同一 order_group 内 paid_at 须一致（首行 " + a.lineNumber() + "）");
            }
            if (!a.cancelledAtRaw().equals(r.cancelledAtRaw())) {
                throw ApiException.badRequest("同一 order_group 内 cancelled_at 须一致（首行 " + a.lineNumber() + "）");
            }
        }
    }

    private void persistImportedOrderGroup(List<ImportCsvRow> lines, ImportPrefetchContext ctx) {
        ImportCsvRow head = lines.get(0);
        OrderStatus target;
        try {
            target = OrderStatus.valueOf(head.statusRaw().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("无效的状态： " + head.statusRaw());
        }

        User user = ctx.usersByUsername().get(head.username().trim());
        if (user == null) {
            throw ApiException.badRequest("用户不存在：" + head.username());
        }
        if (user.getRole() != Role.CUSTOMER) {
            throw ApiException.badRequest("仅可为顾客账号导入订单：" + head.username());
        }

        Instant paidAt = parseImportInstant(head.paidAtRaw(), "paid_at");
        Instant cancelledAt = parseImportInstant(head.cancelledAtRaw(), "cancelled_at");
        validateImportTargetStatus(target, paidAt);

        ShopOrder order = new ShopOrder();
        order.setOrderNo(orderNoGenerator.next());
        Branch defaultBranch =
                branchRepository.findById(1L).orElseThrow(() -> new IllegalStateException("默认分店(branch_id=1)不存在"));
        order.setBranch(defaultBranch);
        order.setUserId(user.getId());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        BigDecimal total = BigDecimal.ZERO;
        for (ImportCsvRow r : lines) {
            CreateOrderLineRequest lineReq = new CreateOrderLineRequest(
                    r.productId(), r.quantity(), parseImportOptionIds(r.optionValueIdsRaw()));
            Product p = ctx.productsById().get(lineReq.productId());
            if (p == null) {
                throw ApiException.notFound("商品不可售");
            }
            BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(lineReq.quantity()));
            total = total.add(lineTotal);
            OrderItem line = new OrderItem();
            line.setProductId(p.getId());
            line.setProductNameSnapshot(p.getName());
            line.setUnitPriceSnapshot(p.getPrice());
            line.setQuantity(lineReq.quantity());
            line.setLineTotal(lineTotal);
            line.setOptionsSnapshot(buildOptionsSnapshot(p, lineReq, ctx.optionValuesById()));
            order.addItem(line);
        }
        order.initAmountFields(total);
        if (target == OrderStatus.PENDING_PAYMENT
                || target == OrderStatus.PAID
                || target == OrderStatus.PREPARING
                || target == OrderStatus.PICKED_UP) {
            productInventoryService.deductForNewPendingOrder(defaultBranch.getId(), order.getItems());
        }
        applyImportedFinalStatus(order, target, paidAt, cancelledAt);
        shopOrderRepository.save(order);
        if (target == OrderStatus.PAID
                || target == OrderStatus.PREPARING
                || target == OrderStatus.PICKED_UP) {
            notifyRankPaid(order.getId());
        }
    }

    private static void validateImportTargetStatus(OrderStatus target, Instant paidAt) {
        if (target == OrderStatus.USER_CANCELLED_AFTER_PAY && paidAt == null) {
            throw ApiException.badRequest("状态 USER_CANCELLED_AFTER_PAY 须填写 paid_at");
        }
    }

    private void applyImportedFinalStatus(ShopOrder order, OrderStatus target, Instant paidAt, Instant cancelledAt) {
        Instant now = Instant.now();
        switch (target) {
            case PENDING_PAYMENT -> {
            }
            case PAID -> {
                Instant t = paidAt != null ? paidAt : now;
                order.setStatus(OrderStatus.PICKED_UP);
                order.setPaidAt(t);
                order.setPickedUpAt(t);
                order.setUpdatedAt(now);
            }
            case PREPARING -> {
                order.setStatus(OrderStatus.PREPARING);
                order.setPaidAt(paidAt != null ? paidAt : now);
                order.setUpdatedAt(now);
            }
            case PICKED_UP -> {
                Instant t = paidAt != null ? paidAt : now;
                order.setStatus(OrderStatus.PICKED_UP);
                order.setPaidAt(t);
                order.setPickedUpAt(t);
                order.setUpdatedAt(now);
            }
            case CANCELLED -> {
                order.setStatus(OrderStatus.CANCELLED);
                order.setCancelledAt(cancelledAt != null ? cancelledAt : now);
                order.setCancelReason(OrderCancelReason.USER_CANCEL);
                order.setUpdatedAt(now);
            }
            case USER_CANCELLED_AFTER_PAY -> {
                order.setStatus(OrderStatus.USER_CANCELLED_AFTER_PAY);
                order.setPaidAt(paidAt);
                Instant c = cancelledAt != null ? cancelledAt : now;
                if (c.isBefore(paidAt)) {
                    c = paidAt.plusSeconds(1);
                }
                order.setCancelledAt(c);
                order.setCancelReason(OrderCancelReason.USER_PAY_WINDOW);
                order.setUpdatedAt(now);
            }
            default -> throw ApiException.badRequest("该状态不支持通过导入创建：" + target);
        }
    }

    private Instant parseImportInstant(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim();
        try {
            return Instant.parse(s);
        } catch (DateTimeParseException ignored) {
        }
        try {
            LocalDateTime ldt = LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"));
            return ldt.atZone(DISPLAY_ZONE).toInstant();
        } catch (DateTimeParseException ignored) {
        }
        try {
            LocalDateTime ldt = LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return ldt.atZone(DISPLAY_ZONE).toInstant();
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest(fieldLabel + " 时间格式无效，示例：2024-06-01 12:00:00 或 ISO-8601");
        }
    }

    private static List<Long> parseImportOptionIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        String[] parts = raw.split(",");
        List<Long> ids = new ArrayList<>();
        for (String p : parts) {
            String t = p.trim();
            if (t.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.parseLong(t));
            } catch (NumberFormatException e) {
                throw ApiException.badRequest("option_value_ids 含无效数字：" + t);
            }
        }
        return ids;
    }

    private static LinkedHashMap<String, Integer> parseImportHeaderRow(List<String> headerCells) {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < headerCells.size(); i++) {
            String key = headerCells.get(i).trim().toLowerCase(Locale.ROOT);
            if (!key.isEmpty()) {
                map.putIfAbsent(key, i);
            }
        }
        return map;
    }

    private static int requireCol(Map<String, Integer> headerIndex, String name) {
        Integer idx = headerIndex.get(name.toLowerCase(Locale.ROOT));
        if (idx == null) {
            throw ApiException.badRequest("表头缺少列：" + name);
        }
        return idx;
    }

    private static int optionalCol(Map<String, Integer> headerIndex, String name) {
        Integer idx = headerIndex.get(name.toLowerCase(Locale.ROOT));
        return idx == null ? -1 : idx;
    }

    /**
     * 极简 RFC4180 风格解析：逗号分隔、双引号包裹、引号内双引号转义。
     */
    private static List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    out.add(cur.toString());
                    cur.setLength(0);
                } else {
                    cur.append(c);
                }
            }
        }
        out.add(cur.toString());
        return out;
    }

    private record ImportPrefetchContext(
            Map<String, User> usersByUsername,
            Map<Long, Product> productsById,
            Map<Long, ProductOptionValue> optionValuesById
    ) {
    }

    private record ImportCsvRow(
            int lineNumber,
            String orderGroup,
            String username,
            String statusRaw,
            long productId,
            int quantity,
            String optionValueIdsRaw,
            String paidAtRaw,
            String cancelledAtRaw
    ) {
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
