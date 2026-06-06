package com.milktea.service;

import com.milktea.domain.Coupon;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.ShopOrder;
import com.milktea.domain.UserCoupon;
import com.milktea.domain.UserCouponStatus;
import com.milktea.repository.UserCouponRepository;
import com.milktea.service.coupon.CouponSettlementMetrics;
import com.milktea.service.coupon.EligibleCouponCache;
import com.milktea.web.dto.OrderCouponOptionDto;
import com.milktea.web.dto.OrderCouponPreviewDto;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * 订单优惠券结算：可用券筛选、默认最优选券、金额计算、预览与支付核销/退单恢复。
 * 优惠力度仅依据 {@code deduct_amount_snapshot}，不解析券名门槛。
 */
@Service
@Transactional(readOnly = true)
public class OrderCouponService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    /** 券后价格计算结果 */
    public record CouponPricing(
            BigDecimal subtotalAmount,
            BigDecimal couponDiscount,
            BigDecimal payableAmount,
            Long selectedUserCouponId
    ) {
    }

    private final UserCouponRepository userCouponRepository;
    private final EligibleCouponCache eligibleCouponCache;
    private final CouponSettlementMetrics metrics;

    public OrderCouponService(
            UserCouponRepository userCouponRepository,
            EligibleCouponCache eligibleCouponCache,
            CouponSettlementMetrics metrics
    ) {
        this.userCouponRepository = userCouponRepository;
        this.eligibleCouponCache = eligibleCouponCache;
        this.metrics = metrics;
    }

    /**
     * 根据商品原价与用户券计算抵扣与实付。
     * couponDiscount = min(deduct_amount_snapshot, subtotal)；payable = subtotal - discount（下限 0）。
     */
    public CouponPricing computePricing(BigDecimal subtotal, UserCoupon ucOrNull) {
        if (ucOrNull == null) {
            return new CouponPricing(subtotal, ZERO, subtotal, null);
        }
        BigDecimal discount = ucOrNull.getDeductAmountSnapshot().min(subtotal);
        BigDecimal payable = subtotal.subtract(discount).max(ZERO);
        return new CouponPricing(subtotal, discount, payable, ucOrNull.getId());
    }

    /** 读取订单商品原价；历史订单无 subtotal 时回退 total_amount。 */
    public BigDecimal resolveSubtotal(ShopOrder order) {
        if (order.getSubtotalAmount() != null) {
            return order.getSubtotalAmount();
        }
        return order.getTotalAmount();
    }

    /**
     * 筛选当前用户对待支付订单可用的 UNUSED 券（截止日当天仍可用，deduct &gt; 0）。
     */
    public List<UserCoupon> listEligible(long userId, BigDecimal subtotal) {
        return metrics.recordListEligible(() -> {
            Optional<List<UserCoupon>> cached = eligibleCouponCache.get(userId);
            if (cached.isPresent()) {
                return cached.get();
            }
            LocalDate today = LocalDate.now(BUSINESS_ZONE);
            List<UserCoupon> eligible = userCouponRepository.findEligibleUnusedWithCoupon(
                    userId, UserCouponStatus.UNUSED, today, ZERO
            );
            eligibleCouponCache.put(userId, eligible);
            return eligible;
        });
    }

    /** 券核销、兑换、退单恢复后失效可用券缓存。 */
    public void invalidateEligibleCache(long userId) {
        eligibleCouponCache.invalidate(userId);
    }

    /**
     * 默认最优券：deduct 降序 → obtained_at 升序 → id 升序。
     */
    public UserCoupon pickBest(List<UserCoupon> eligible) {
        return eligible.stream()
                .max(Comparator
                        .comparing(UserCoupon::getDeductAmountSnapshot)
                        .thenComparing(UserCoupon::getObtainedAt, Comparator.reverseOrder())
                        .thenComparing(UserCoupon::getId, Comparator.reverseOrder()))
                .orElse(null);
    }

    public List<OrderCouponOptionDto> toOptionDtos(List<UserCoupon> eligible) {
        return eligible.stream()
                .map(uc -> new OrderCouponOptionDto(
                        uc.getId(),
                        couponTitle(uc),
                        uc.getDeductAmountSnapshot(),
                        uc.getValidUntilSnapshot().toString(),
                        true,
                        null
                ))
                .toList();
    }

    /**
     * 待支付订单预览：校验券可用后返回最新金额，不写库。
     */
    public OrderCouponPreviewDto preview(ShopOrder order, long userId, Long userCouponId) {
        ensurePendingPayment(order);
        BigDecimal subtotal = resolveSubtotal(order);
        UserCoupon selected = resolveSelectedCoupon(userId, subtotal, userCouponId);
        CouponPricing pricing = computePricing(subtotal, selected);
        return new OrderCouponPreviewDto(
                pricing.subtotalAmount(),
                pricing.couponDiscount(),
                pricing.payableAmount(),
                pricing.selectedUserCouponId(),
                selected != null ? couponTitle(selected) : null
        );
    }

    /**
     * 支付前解析并校验用户券；userCouponId 为 null 表示不使用券。
     */
    public CouponPricing resolveForPay(ShopOrder order, long userId, Long userCouponId) {
        ensurePendingPayment(order);
        BigDecimal subtotal = resolveSubtotal(order);
        UserCoupon selected = resolveSelectedCoupon(userId, subtotal, userCouponId);
        return computePricing(subtotal, selected);
    }

    /**
     * 条件核销用户券；rows=0 时抛出冲突（券已被使用或不可用）。
     */
    @Transactional
    public void redeemForPay(long userCouponId, long userId, long orderId) {
        int rows = userCouponRepository.markUsedIfUnused(userCouponId, userId, orderId);
        if (rows == 0) {
            metrics.incrementPayCouponConflict();
            throw ApiException.conflict("优惠券已被使用或不可用");
        }
        invalidateEligibleCache(userId);
    }

    /** 支付后退单成功时恢复用户券为 UNUSED。 */
    @Transactional
    public void restoreOnCancel(ShopOrder order) {
        Long ucId = order.getUserCouponId();
        if (ucId == null) {
            return;
        }
        userCouponRepository.restoreIfUsedOnOrder(ucId, order.getId());
        invalidateEligibleCache(order.getUserId());
    }

    /** 从已支付订单快照构建展示用计价（只读）。 */
    public CouponPricing pricingFromSnapshot(ShopOrder order) {
        BigDecimal subtotal = resolveSubtotal(order);
        BigDecimal discount = order.getCouponDiscountAmount() != null
                ? order.getCouponDiscountAmount()
                : ZERO;
        BigDecimal payable = order.getPayableAmount() != null
                ? order.getPayableAmount()
                : order.getTotalAmount();
        return new CouponPricing(subtotal, discount, payable, order.getUserCouponId());
    }

    public String resolveCouponTitleForOrder(ShopOrder order) {
        Long ucId = order.getUserCouponId();
        if (ucId == null) {
            return null;
        }
        return userCouponRepository.findByIdAndUser_IdWithCoupon(ucId, order.getUserId())
                .map(this::couponTitle)
                .orElse(null);
    }

    private UserCoupon resolveSelectedCoupon(long userId, BigDecimal subtotal, Long userCouponId) {
        if (userCouponId == null) {
            return null;
        }
        UserCoupon uc = userCouponRepository.findByIdAndUser_IdWithCoupon(userCouponId, userId)
                .orElseThrow(() -> ApiException.unprocessable("优惠券不可用"));
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        if (!isEligible(uc, today)) {
            throw ApiException.unprocessable("优惠券不可用");
        }
        return uc;
    }

    /** 可用券判定：UNUSED、截止日当天仍可用、减免金额 &gt; 0。 */
    private static boolean isEligible(UserCoupon uc, LocalDate today) {
        if (uc.getStatus() != UserCouponStatus.UNUSED) {
            return false;
        }
        // Q3：valid_until_snapshot 截止日当天仍可用
        if (uc.getValidUntilSnapshot().isBefore(today)) {
            return false;
        }
        return uc.getDeductAmountSnapshot().compareTo(ZERO) > 0;
    }

    private static void ensurePendingPayment(ShopOrder order) {
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("订单非待支付，不可预览或变更优惠券");
        }
    }

    private String couponTitle(UserCoupon uc) {
        Coupon c = uc.getCoupon();
        return c != null ? c.getTitle() : "优惠券";
    }
}
