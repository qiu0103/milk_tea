package com.milktea.service.promo;

import com.milktea.config.PromoGiftProperties;
import com.milktea.domain.Coupon;
import com.milktea.domain.CouponIssueChannel;
import com.milktea.domain.CouponShelfStatus;
import com.milktea.domain.PromoCampaign;
import com.milktea.domain.PromoPopupAction;
import com.milktea.domain.Role;
import com.milktea.domain.User;
import com.milktea.domain.UserCoupon;
import com.milktea.domain.UserCouponObtainSource;
import com.milktea.domain.UserPromoClaim;
import com.milktea.domain.UserPromoPopupLog;
import com.milktea.repository.CouponRepository;
import com.milktea.repository.UserPromoClaimRepository;
import com.milktea.repository.UserPromoPopupLogRepository;
import com.milktea.repository.UserRepository;
import com.milktea.security.AuthUser;
import com.milktea.service.OrderCouponService;
import com.milktea.service.PointsMallService;
import com.milktea.web.dto.PromoClaimResponse;
import com.milktea.web.dto.PromoPopupCouponDto;
import com.milktea.web.dto.PromoPopupDto;
import com.milktea.web.error.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * 自动赠券弹窗：资格判定、每日频控、零积分领取与关闭审计。
 */
@Service
@Transactional(readOnly = true)
public class PromoGiftService {

    static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DAY_KEY = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(BUSINESS_ZONE);

    private final PromoGiftProperties properties;
    private final Optional<PromoGiftRedisStore> redisStore;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final UserPromoClaimRepository userPromoClaimRepository;
    private final UserPromoPopupLogRepository userPromoPopupLogRepository;
    private final PointsMallService pointsMallService;
    private final OrderCouponService orderCouponService;

    public PromoGiftService(
            PromoGiftProperties properties,
            Optional<PromoGiftRedisStore> redisStore,
            UserRepository userRepository,
            CouponRepository couponRepository,
            UserPromoClaimRepository userPromoClaimRepository,
            UserPromoPopupLogRepository userPromoPopupLogRepository,
            PointsMallService pointsMallService,
            OrderCouponService orderCouponService
    ) {
        this.properties = properties;
        this.redisStore = redisStore;
        this.userRepository = userRepository;
        this.couponRepository = couponRepository;
        this.userPromoClaimRepository = userPromoClaimRepository;
        this.userPromoPopupLogRepository = userPromoPopupLogRepository;
        this.pointsMallService = pointsMallService;
        this.orderCouponService = orderCouponService;
    }

    /** 登录成功前缓存「更新前」的 last_login_at，供本次会话回流判定（R-03）。 */
    public void cachePreviousLogin(long userId, Instant previousLastLogin) {
        redisStore.ifPresent(store -> store.cachePreviousLogin(userId, previousLastLogin));
    }

    /**
     * 弹窗查询：新人优先 → 回流；返回 show=true 前写入当日频控（R-10）。
     * 需写库（popup_log / Redis 标记），不可沿用类级 readOnly。
     */
    @Transactional
    public PromoPopupDto checkPopup(AuthUser user) {
        ensureCustomer(user);
        long userId = user.id();
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        if (popupAlreadyShownToday(userId, today)) {
            return PromoPopupDto.hidden();
        }

        Instant previousLogin = resolvePreviousLoginForPromo(userId);
        Instant now = Instant.now();

        // 1. 新人优先（R-09）
        if (!userPromoClaimRepository.existsByUser_IdAndCampaign(userId, PromoCampaign.NEW_USER)) {
            Coupon newUserCoupon = findOnShelfGiftCoupon(CouponIssueChannel.NEW_USER_GIFT, today);
            if (newUserCoupon != null) {
                markPopupShownToday(userId, today, PromoCampaign.NEW_USER, PromoPopupAction.SHOWN, null);
                return PromoPopupDto.show(PromoCampaign.NEW_USER, toCouponDto(newUserCoupon));
            }
        }

        // 2. 回流（自然日 ≥ returnInactiveDays）
        if (isReturnUserByCalendarDay(previousLogin, now)) {
            String eventKey = buildReturnEventKey(userId, previousLogin);
            if (!userPromoClaimRepository.existsByReturnEventKey(eventKey)) {
                Coupon returnCoupon = findOnShelfGiftCoupon(CouponIssueChannel.RETURN_USER_GIFT, today);
                if (returnCoupon != null) {
                    markPopupShownToday(userId, today, PromoCampaign.RETURN_USER, PromoPopupAction.SHOWN, eventKey);
                    return PromoPopupDto.show(PromoCampaign.RETURN_USER, toCouponDto(returnCoupon));
                }
            }
        }

        return PromoPopupDto.hidden();
    }

    @Transactional
    public PromoClaimResponse claim(AuthUser user, PromoCampaign campaign) {
        ensureCustomer(user);
        long userId = user.id();
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        Instant now = Instant.now();

        Coupon coupon;
        String eventKey;
        UserCouponObtainSource obtainSource;

        if (campaign == PromoCampaign.NEW_USER) {
            if (userPromoClaimRepository.existsByUser_IdAndCampaign(userId, PromoCampaign.NEW_USER)) {
                return existingClaimResponse(userId, PromoCampaign.NEW_USER);
            }
            coupon = findOnShelfGiftCoupon(CouponIssueChannel.NEW_USER_GIFT, today);
            if (coupon == null) {
                throw ApiException.notFound("优惠券不存在或已下架");
            }
            eventKey = newUserEventKey(userId);
            obtainSource = UserCouponObtainSource.NEW_USER_GIFT;
        } else if (campaign == PromoCampaign.RETURN_USER) {
            eventKey = resolveReturnEventKeyForClaim(userId, today);
            if (eventKey == null) {
                throw promoNotEligible("当前不符合回流赠券条件");
            }
            if (userPromoClaimRepository.existsByReturnEventKey(eventKey)) {
                return existingClaimByEventKey(eventKey);
            }
            coupon = findOnShelfGiftCoupon(CouponIssueChannel.RETURN_USER_GIFT, today);
            if (coupon == null) {
                throw ApiException.notFound("优惠券不存在或已下架");
            }
            obtainSource = UserCouponObtainSource.RETURN_USER_GIFT;
        } else {
            throw ApiException.badRequest("无效的活动类型");
        }

        User owner = userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("用户不存在"));
        try {
            UserCoupon uc = pointsMallService.createUserCouponSnapshot(owner, coupon, obtainSource, now);
            UserPromoClaim claim = new UserPromoClaim();
            claim.setUser(owner);
            claim.setCampaign(campaign);
            claim.setCouponId(coupon.getId());
            claim.setUserCouponId(uc.getId());
            claim.setReturnEventKey(eventKey);
            claim.setCreatedAt(now);
            userPromoClaimRepository.save(claim);

            markPopupClaimedIfPresent(userId, today);
            orderCouponService.invalidateEligibleCache(userId);

            return new PromoClaimResponse(
                    uc.getId(),
                    coupon.getTitle(),
                    coupon.getDeductAmount(),
                    coupon.getValidUntil().toString(),
                    "领取成功"
            );
        } catch (DataIntegrityViolationException ex) {
            if (campaign == PromoCampaign.NEW_USER) {
                return existingClaimResponse(userId, PromoCampaign.NEW_USER);
            }
            return existingClaimByEventKey(eventKey);
        }
    }

    /** 关闭弹窗：仅审计，频控已在 popup 查询时写入（R-10）。 */
    @Transactional
    public void dismiss(AuthUser user, PromoCampaign campaign) {
        ensureCustomer(user);
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        userPromoPopupLogRepository.findByUser_IdAndPopupDate(user.id(), today).ifPresent(log -> {
            log.setAction(PromoPopupAction.DISMISSED);
            log.setCampaign(campaign);
        });
    }

    /** 自然日口径回流判定：上次登录日与本次相差 ≥ inactiveDays（R-02）。 */
    static boolean isReturnUserByCalendarDay(Instant previousLastLogin, Instant now, int inactiveDays) {
        if (previousLastLogin == null) {
            return false;
        }
        LocalDate prev = previousLastLogin.atZone(BUSINESS_ZONE).toLocalDate();
        LocalDate curr = now.atZone(BUSINESS_ZONE).toLocalDate();
        return ChronoUnit.DAYS.between(prev, curr) >= inactiveDays;
    }

    static String buildReturnEventKey(long userId, Instant previousLastLogin) {
        LocalDate prev = previousLastLogin.atZone(BUSINESS_ZONE).toLocalDate();
        return userId + ":" + prev;
    }

    static String newUserEventKey(long userId) {
        return "NEW_USER:" + userId;
    }

    private boolean isReturnUserByCalendarDay(Instant previousLastLogin, Instant now) {
        return isReturnUserByCalendarDay(previousLastLogin, now, properties.getReturnInactiveDays());
    }

    private Instant resolvePreviousLoginForPromo(long userId) {
        if (redisStore.isPresent()) {
            return redisStore.get().consumePreviousLogin(userId);
        }
        return null;
    }

    private Coupon findOnShelfGiftCoupon(CouponIssueChannel channel, LocalDate today) {
        return couponRepository
                .findFirstByIssueChannelAndStatusAndValidUntilGreaterThanEqualOrderByListedAtDesc(
                        channel, CouponShelfStatus.ON_SHELF, today)
                .orElse(null);
    }

    private boolean popupAlreadyShownToday(long userId, LocalDate today) {
        String dayKey = formatDayKey(today);
        if (redisStore.isPresent() && redisStore.get().popupShownTodayInRedis(userId, dayKey)) {
            return true;
        }
        return userPromoPopupLogRepository.existsByUser_IdAndPopupDate(userId, today);
    }

    /**
     * 领取回流券时从当日弹窗日志还原 eventKey（popup 查询已消费 Redis prev-login）。
     */
    private String resolveReturnEventKeyForClaim(long userId, LocalDate today) {
        return userPromoPopupLogRepository.findByUser_IdAndPopupDate(userId, today)
                .map(UserPromoPopupLog::getReturnEventKey)
                .filter(k -> k != null && !k.isBlank())
                .orElse(null);
    }

    private void markPopupShownToday(
            long userId,
            LocalDate today,
            PromoCampaign campaign,
            PromoPopupAction action,
            String returnEventKey
    ) {
        String dayKey = formatDayKey(today);
        redisStore.ifPresent(store -> store.markPopupShownToday(userId, dayKey));

        if (userPromoPopupLogRepository.existsByUser_IdAndPopupDate(userId, today)) {
            return;
        }
        User owner = userRepository.getReferenceById(userId);
        UserPromoPopupLog log = new UserPromoPopupLog();
        log.setUser(owner);
        log.setPopupDate(today);
        log.setCampaign(campaign);
        log.setAction(action);
        log.setReturnEventKey(returnEventKey);
        log.setCreatedAt(Instant.now());
        try {
            userPromoPopupLogRepository.save(log);
        } catch (DataIntegrityViolationException ignored) {
            // 并发 popup 请求：唯一索引保证每日至多一条
        }
    }

    private void markPopupClaimedIfPresent(long userId, LocalDate today) {
        userPromoPopupLogRepository.findByUser_IdAndPopupDate(userId, today).ifPresent(log -> {
            if (log.getAction() == PromoPopupAction.SHOWN) {
                log.setAction(PromoPopupAction.CLAIMED);
            }
        });
    }

    private PromoClaimResponse existingClaimResponse(long userId, PromoCampaign campaign) {
        UserPromoClaim existing = userPromoClaimRepository
                .findByUser_IdAndCampaign(userId, campaign)
                .orElseThrow(() -> promoAlreadyClaimed());
        return buildClaimResponseFromExisting(existing);
    }

    private PromoClaimResponse existingClaimByEventKey(String eventKey) {
        UserPromoClaim existing = userPromoClaimRepository
                .findByReturnEventKey(eventKey)
                .orElseThrow(() -> promoAlreadyClaimed());
        return buildClaimResponseFromExisting(existing);
    }

    private PromoClaimResponse buildClaimResponseFromExisting(UserPromoClaim existing) {
        Coupon coupon = couponRepository.findById(existing.getCouponId())
                .orElseThrow(() -> ApiException.notFound("优惠券不存在"));
        return new PromoClaimResponse(
                existing.getUserCouponId(),
                coupon.getTitle(),
                coupon.getDeductAmount(),
                coupon.getValidUntil().toString(),
                "领取成功"
        );
    }

    private static PromoPopupCouponDto toCouponDto(Coupon coupon) {
        return new PromoPopupCouponDto(
                coupon.getId(),
                coupon.getTitle(),
                coupon.getDeductAmount(),
                coupon.getValidUntil().toString()
        );
    }

    private static String formatDayKey(LocalDate today) {
        return DAY_KEY.format(today.atStartOfDay(BUSINESS_ZONE));
    }

    private static void ensureCustomer(AuthUser user) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可参与赠券活动");
        }
    }

    private static ApiException promoNotEligible(String message) {
        return new ApiException(org.springframework.http.HttpStatus.CONFLICT, "PROMO_NOT_ELIGIBLE", message);
    }

    private static ApiException promoAlreadyClaimed() {
        return new ApiException(org.springframework.http.HttpStatus.CONFLICT, "PROMO_ALREADY_CLAIMED", "已领取过该券");
    }
}
