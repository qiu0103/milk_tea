package com.milktea.service;

import com.milktea.domain.Coupon;
import com.milktea.domain.CouponShelfStatus;
import com.milktea.domain.ExchangeTargetType;
import com.milktea.domain.PointChangeType;
import com.milktea.domain.PointsExchange;
import com.milktea.domain.User;
import com.milktea.domain.UserCoupon;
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

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final CouponRepository couponRepository;
    private final UserCouponRepository userCouponRepository;
    private final PointsExchangeRepository pointsExchangeRepository;
    private final UserPointLogRepository userPointLogRepository;
    private final UserRepository userRepository;
    private final UserPointService userPointService;

    /** 创建 PointsMallService 实例。 */
    public PointsMallService(
            CouponRepository couponRepository,
            UserCouponRepository userCouponRepository,
            PointsExchangeRepository pointsExchangeRepository,
            UserPointLogRepository userPointLogRepository,
            UserRepository userRepository,
            UserPointService userPointService
    ) {
        this.couponRepository = couponRepository;
        this.userCouponRepository = userCouponRepository;
        this.pointsExchangeRepository = pointsExchangeRepository;
        this.userPointLogRepository = userPointLogRepository;
        this.userRepository = userRepository;
        this.userPointService = userPointService;
    }

    /** 查询exchangeablecoupons列表。 */
    public List<ExchangeableCouponDto> listExchangeableCoupons(AuthUser user) {
        ensureCustomer(user);
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        return couponRepository
                .findByStatusAndValidUntilGreaterThanEqualOrderByListedAtDesc(CouponShelfStatus.ON_SHELF, today)
                .stream()
                .map(this::toExchangeableDto)
                .toList();
    }

    /** 查询my积分logs列表。 */
    public PageResponse<PointLogEntryDto> listMyPointLogs(AuthUser user, int page, int size) {
        ensureCustomer(user);
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        User u = userRepository.findById(user.id()).orElseThrow(() -> ApiException.notFound("用户不存在"));
        var result = userPointLogRepository.findByUserOrderByCreatedAtDesc(u, pr);
        /** 映射积分日志分页。 */
        return mapPointLogPage(result);
    }

    /** 查询myexchanges列表。 */
    public PageResponse<UserExchangeEntryDto> listMyExchanges(AuthUser user, int page, int size) {
        ensureCustomer(user);
        PageRequest pr = PageRequest.of(normalizePage(page), clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
        User u = userRepository.findById(user.id()).orElseThrow(() -> ApiException.notFound("用户不存在"));
        Page<PointsExchange> result = pointsExchangeRepository.findByUserOrderByCreatedAtDesc(u, pr);
        /** 映射兑换分页。 */
        return mapExchangePage(result);
    }

    /** 查询mycoupons列表。 */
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

    /** 兑换优惠券。 */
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
        /** 生成unique兑换编号。 */
        String exchangeNo = generateUniqueExchangeNo();

        userPointService.adjustPointsAndLog(
                user.id(),
                -cost,
                PointChangeType.DEDUCT,
                exchangeNo,
                "兑换优惠券：" + coupon.getTitle()
        );

        /** 处理积分商城的 UserCoupon 逻辑。 */
        UserCoupon uc = new UserCoupon();
        uc.setUser(owner);
        uc.setCoupon(coupon);
        uc.setStatus(UserCouponStatus.UNUSED);
        uc.setDeductAmountSnapshot(coupon.getDeductAmount());
        uc.setValidUntilSnapshot(coupon.getValidUntil());
        uc.setObtainedAt(now);
        userCouponRepository.save(uc);

        /** 处理积分商城的 PointsExchange 逻辑。 */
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
        /** 兑换优惠券响应。 */
        return new RedeemCouponResponse(exchangeNo, remaining);
    }

    /** 转换为my优惠券DTO。 */
    private MyCouponDto toMyCouponDto(UserCoupon uc, LocalDate today) {
        Coupon c = uc.getCoupon();
        String title = c != null ? c.getTitle() : "优惠券";
        BigDecimal amount = uc.getDeductAmountSnapshot();
        String validUntil = uc.getValidUntilSnapshot().toString();
        /** 解析优惠券display状态。 */
        String display = resolveCouponDisplayStatus(uc, today);
        String obtainedAt = uc.getObtainedAt().toString();
        /** 处理积分商城的 MyCouponDto 逻辑。 */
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

    /** 解析优惠券display状态。 */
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

    /** 转换为exchangeableDTO。 */
    private ExchangeableCouponDto toExchangeableDto(Coupon c) {
        /** 处理积分商城的 ExchangeableCouponDto 逻辑。 */
        return new ExchangeableCouponDto(
                c.getId(),
                c.getTitle(),
                c.getDeductAmount(),
                c.getPointsRequired(),
                c.getValidUntil().toString(),
                c.getListedAt().toString()
        );
    }

    /** 映射积分日志分页。 */
    private PageResponse<PointLogEntryDto> mapPointLogPage(Page<com.milktea.domain.UserPointLog> page) {
        List<PointLogEntryDto> content = page.getContent().stream()
                .map(l -> new PointLogEntryDto(
                        l.getChangeType().name(),
                        l.getDelta(),
                        l.getRelatedNo(),
                        l.getRemark(),
                        l.getBalanceAfter(),
                        l.getCreatedAt().toString()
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

    /** 映射兑换分页。 */
    private PageResponse<UserExchangeEntryDto> mapExchangePage(Page<PointsExchange> page) {
        List<UserExchangeEntryDto> content = page.getContent().stream()
                .map(ex -> {
                    /** 解析兑换目标名称。 */
                    String name = resolveExchangeTargetName(ex);
                    /** 处理积分商城的 UserExchangeEntryDto 逻辑。 */
                    return new UserExchangeEntryDto(
                            ex.getTargetType().name(),
                            name,
                            ex.getPointsSpent(),
                            ex.getExchangeNo(),
                            ex.getCreatedAt().toString()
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

    /** 解析兑换目标名称。 */
    private String resolveExchangeTargetName(PointsExchange ex) {
        if (ex.getTargetType() == ExchangeTargetType.COUPON) {
            return couponRepository.findById(ex.getTargetId()).map(Coupon::getTitle).orElse("(优惠券已删除)");
        }
        return "奶茶兑换（预留）";
    }

    /** 生成unique兑换编号。 */
    private String generateUniqueExchangeNo() {
        for (int i = 0; i < 8; i++) {
            String day = EXCHANGE_NO_DAY.format(Instant.now());
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
            String no = "PM" + day + suffix;
            if (!pointsExchangeRepository.existsByExchangeNo(no)) {
                return no;
            }
        }
        /** 处理积分商城的 IllegalStateException 逻辑。 */
        throw new IllegalStateException("生成兑换单号失败");
    }

    /** 确保顾客。 */
    private static void ensureCustomer(AuthUser user) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可使用积分商城");
        }
    }

    /** 规范化分页。 */
    private static int normalizePage(int page) {
        return Math.max(0, page);
    }

    /** 处理积分商城的 clampSize 逻辑。 */
    private static int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
