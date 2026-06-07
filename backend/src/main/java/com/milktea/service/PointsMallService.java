package com.milktea.service;

import com.milktea.domain.Coupon;
import com.milktea.domain.CouponIssueChannel;
import com.milktea.domain.CouponShelfStatus;
import com.milktea.domain.ExchangeTargetType;
import com.milktea.domain.PointChangeType;
import com.milktea.domain.PointsExchange;
import com.milktea.domain.User;
import com.milktea.domain.UserCoupon;
import com.milktea.domain.UserCouponObtainSource;
import com.milktea.domain.UserCouponStatus;
import com.milktea.repository.CouponRepository;
import com.milktea.repository.PointsExchangeRepository;
import com.milktea.repository.UserCouponRepository;
import com.milktea.repository.UserPointLogRepository;
import com.milktea.repository.UserRepository;
import com.milktea.security.AuthUser;
import com.milktea.domain.Role;
import com.milktea.web.dto.ExchangeableCouponDto;
import com.milktea.web.dto.MyCouponDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.dto.PointLogEntryDto;
import com.milktea.web.dto.RedeemCouponResponse;
import com.milktea.web.dto.UserExchangeEntryDto;
import com.milktea.web.error.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PointsMallService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter EXCHANGE_NO_DAY = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(BUSINESS_ZONE);
    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(BUSINESS_ZONE);

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final CouponRepository couponRepository;
    private final UserCouponRepository userCouponRepository;
    private final PointsExchangeRepository pointsExchangeRepository;
    private final UserPointLogRepository userPointLogRepository;
    private final UserRepository userRepository;
    private final UserPointService userPointService;
    private final OrderCouponService orderCouponService;

    public PointsMallService(
            CouponRepository couponRepository,
            UserCouponRepository userCouponRepository,
            PointsExchangeRepository pointsExchangeRepository,
            UserPointLogRepository userPointLogRepository,
            UserRepository userRepository,
            UserPointService userPointService,
            OrderCouponService orderCouponService
    ) {
        this.couponRepository = couponRepository;
        this.userCouponRepository = userCouponRepository;
        this.pointsExchangeRepository = pointsExchangeRepository;
        this.userPointLogRepository = userPointLogRepository;
        this.userRepository = userRepository;
        this.userPointService = userPointService;
        this.orderCouponService = orderCouponService;
    }

    public List<ExchangeableCouponDto> listExchangeableCoupons(AuthUser user) {
        ensureCustomer(user);
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        // 仅积分商城渠道可兑换，赠送券不出现（R-11）
        return couponRepository
                .findByIssueChannelAndStatusAndValidUntilGreaterThanEqualOrderByListedAtDesc(
                        CouponIssueChannel.POINTS_MALL, CouponShelfStatus.ON_SHELF, today)
                .stream()
                .map(this::toExchangeableDto)
                .toList();
    }

    public PageResponse<PointLogEntryDto> listMyPointLogs(AuthUser user, int page, int size) {
        ensureCustomer(user);
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        User u = userRepository.findById(user.id()).orElseThrow(() -> ApiException.notFound("用户不存在"));
        var result = userPointLogRepository.findByUserOrderByCreatedAtDesc(u, pr);
        return mapPointLogPage(result);
    }

    public PageResponse<UserExchangeEntryDto> listMyExchanges(AuthUser user, int page, int size) {
        ensureCustomer(user);
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        User u = userRepository.findById(user.id()).orElseThrow(() -> ApiException.notFound("用户不存在"));
        Page<PointsExchange> result = pointsExchangeRepository.findByUserOrderByCreatedAtDesc(u, pr);
        return mapExchangePage(result);
    }

    public PageResponse<MyCouponDto> listMyCoupons(AuthUser user, int page, int size) {
        ensureCustomer(user);
        userRepository.findById(user.id()).orElseThrow(() -> ApiException.notFound("用户不存在"));
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "obtainedAt"));
        Page<UserCoupon> result = userCouponRepository.findByUser_IdOrderByObtainedAtDesc(user.id(), pr);
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        List<MyCouponDto> content = result.getContent().stream()
                .map(uc -> toMyCouponDto(uc, today))
                .toList();
        return new PageResponse<>(
                content,
                result.getTotalElements(),
                result.getNumber(),
                result.getSize(),
                result.getTotalPages(),
                result.isLast()
        );
    }

    @Transactional
    public RedeemCouponResponse redeemCoupon(AuthUser user, long couponId) {
        ensureCustomer(user);
        Coupon coupon = couponRepository.findById(couponId).orElseThrow(() -> ApiException.notFound("优惠券不存在"));
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        if (coupon.getStatus() != CouponShelfStatus.ON_SHELF) {
            throw ApiException.conflict("该优惠券不可兑换");
        }
        if (coupon.getValidUntil().isBefore(today)) {
            throw ApiException.conflict("优惠券已过期");
        }
        int cost = coupon.getPointsRequired();
        if (cost <= 0) {
            throw ApiException.badRequest("兑换所需积分无效");
        }

        User owner = userRepository.findById(user.id()).orElseThrow(() -> ApiException.notFound("用户不存在"));
        Instant now = Instant.now();
        String exchangeNo = generateUniqueExchangeNo();

        userPointService.adjustPointsAndLog(
                user.id(),
                -cost,
                PointChangeType.DEDUCT,
                exchangeNo,
                "兑换优惠券：" + coupon.getTitle()
        );

        UserCoupon uc = createUserCouponSnapshot(owner, coupon, UserCouponObtainSource.REDEEM, now);
        orderCouponService.invalidateEligibleCache(user.id());

        PointsExchange ex = new PointsExchange();
        ex.setUser(owner);
        ex.setTargetType(ExchangeTargetType.COUPON);
        ex.setTargetId(coupon.getId());
        ex.setPointsSpent(cost);
        ex.setExchangeNo(exchangeNo);
        ex.setUserCouponId(uc.getId());
        ex.setCreatedAt(now);
        pointsExchangeRepository.save(ex);

        int remaining = userPointService.getTotalPointsOrMigrate(user.id());
        return new RedeemCouponResponse(exchangeNo, remaining);
    }

    /**
     * 写入用户券快照（积分兑换与弹窗赠送共用，R-07 赠送不扣积分）。
     */
    @Transactional
    public UserCoupon createUserCouponSnapshot(
            User owner,
            Coupon coupon,
            UserCouponObtainSource source,
            Instant now
    ) {
        UserCoupon uc = new UserCoupon();
        uc.setUser(owner);
        uc.setCoupon(coupon);
        uc.setObtainSource(source);
        uc.setStatus(UserCouponStatus.UNUSED);
        uc.setDeductAmountSnapshot(coupon.getDeductAmount());
        uc.setValidUntilSnapshot(coupon.getValidUntil());
        uc.setObtainedAt(now);
        return userCouponRepository.save(uc);
    }

    private MyCouponDto toMyCouponDto(UserCoupon uc, LocalDate today) {
        Coupon c = uc.getCoupon();
        String title = c != null ? c.getTitle() : "优惠券";
        BigDecimal amount = uc.getDeductAmountSnapshot();
        String validUntil = uc.getValidUntilSnapshot().toString();
        String display = resolveCouponDisplayStatus(uc, today);
        String obtainedAt = formatInstant(uc.getObtainedAt());
        return new MyCouponDto(
                uc.getId(),
                title,
                amount,
                validUntil,
                display,
                obtainedAt,
                uc.getUsedOrderId()
        );
    }

    private static String resolveCouponDisplayStatus(UserCoupon uc, LocalDate today) {
        if (uc.getStatus() == UserCouponStatus.USED) {
            return "已使用";
        }
        if (uc.getStatus() == UserCouponStatus.EXPIRED) {
            return "已失效";
        }
        if (uc.getValidUntilSnapshot().isBefore(today)) {
            return "已失效";
        }
        return "待使用";
    }

    private ExchangeableCouponDto toExchangeableDto(Coupon c) {
        return new ExchangeableCouponDto(
                c.getId(),
                c.getTitle(),
                c.getDeductAmount(),
                c.getPointsRequired(),
                c.getValidUntil().toString(),
                formatInstant(c.getListedAt())
        );
    }

    private PageResponse<PointLogEntryDto> mapPointLogPage(Page<com.milktea.domain.UserPointLog> page) {
        List<PointLogEntryDto> content = page.getContent().stream()
                .map(l -> new PointLogEntryDto(
                        l.getChangeType().name(),
                        l.getDelta(),
                        l.getRelatedNo(),
                        l.getRemark(),
                        l.getBalanceAfter(),
                        formatInstant(l.getCreatedAt())
                ))
                .toList();
        return new PageResponse<>(
                content,
                page.getTotalElements(),
                page.getNumber(),
                page.getSize(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    private PageResponse<UserExchangeEntryDto> mapExchangePage(Page<PointsExchange> page) {
        List<UserExchangeEntryDto> content = page.getContent().stream()
                .map(ex -> {
                    String name = resolveExchangeTargetName(ex);
                    return new UserExchangeEntryDto(
                            ex.getTargetType().name(),
                            name,
                            ex.getPointsSpent(),
                            ex.getExchangeNo(),
                            formatInstant(ex.getCreatedAt())
                    );
                })
                .toList();
        return new PageResponse<>(
                content,
                page.getTotalElements(),
                page.getNumber(),
                page.getSize(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    private String resolveExchangeTargetName(PointsExchange ex) {
        if (ex.getTargetType() == ExchangeTargetType.COUPON) {
            return couponRepository.findById(ex.getTargetId()).map(Coupon::getTitle).orElse("(优惠券已删除)");
        }
        return "奶茶兑换（预留）";
    }

    private String generateUniqueExchangeNo() {
        for (int i = 0; i < 8; i++) {
            String day = EXCHANGE_NO_DAY.format(Instant.now());
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
            String no = "PM" + day + suffix;
            if (!pointsExchangeRepository.existsByExchangeNo(no)) {
                return no;
            }
        }
        throw new IllegalStateException("生成兑换单号失败");
    }

    private static String formatInstant(Instant instant) {
        return DISPLAY_TIME.format(instant);
    }

    private static void ensureCustomer(AuthUser user) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可使用积分商城");
        }
    }

    private static int normalizePage(int page) {
        return Math.max(0, page);
    }

    private static int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
