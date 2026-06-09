package com.milktea.config;

import com.milktea.domain.Coupon;
import com.milktea.domain.CouponIssueChannel;
import com.milktea.domain.CouponShelfStatus;
import com.milktea.repository.CouponRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * 启动时幂等写入蜜雪冰城风格测试优惠券（含新人/回流赠送券种子）。
 */
@Service
public class MixueTestCouponSeedService {

    private static final Logger log = LoggerFactory.getLogger(MixueTestCouponSeedService.class);

    private record SeedCoupon(
            String title,
            BigDecimal deductAmount,
            int pointsRequired,
            LocalDate validUntil,
            CouponShelfStatus status,
            CouponIssueChannel issueChannel
    ) {}

    private static List<SeedCoupon> buildCatalog(LocalDate today) {
        LocalDate farFuture = today.plusYears(1);
        return List.of(
                new SeedCoupon("新人专享1元券", bd("1.00"), 50, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                new SeedCoupon("冰鲜柠檬水专享券", bd("2.00"), 80, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                new SeedCoupon("满10减2", bd("2.00"), 100, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                new SeedCoupon("满15减3", bd("3.00"), 150, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                new SeedCoupon("满20减5", bd("5.00"), 200, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                new SeedCoupon("满30减8", bd("8.00"), 300, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                new SeedCoupon("圣代品类5折券", bd("3.00"), 120, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                new SeedCoupon("咖啡品类满减券", bd("3.00"), 130, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                new SeedCoupon("生日特权券", bd("5.00"), 0, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.BIRTHDAY_GIFT),
                new SeedCoupon("超值免单券", bd("10.00"), 500, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.POINTS_MALL),
                // 自动赠券弹窗演示券（R-06）
                new SeedCoupon("新人专享5元券", bd("5.00"), 0, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.NEW_USER_GIFT),
                new SeedCoupon("欢迎回来3元券", bd("3.00"), 0, farFuture, CouponShelfStatus.ON_SHELF, CouponIssueChannel.RETURN_USER_GIFT)
        );
    }

    private final CouponRepository couponRepository;

    public MixueTestCouponSeedService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Transactional
    public int seed() {
        LocalDate today = LocalDate.now();
        List<SeedCoupon> catalog = buildCatalog(today);
        int created = 0;
        int repaired = 0;
        for (SeedCoupon seed : catalog) {
            if (!couponRepository.existsByTitle(seed.title())) {
                Coupon c = new Coupon();
                c.setTitle(seed.title());
                c.setDeductAmount(seed.deductAmount());
                c.setPointsRequired(seed.pointsRequired());
                c.setValidUntil(seed.validUntil());
                c.setListedAt(Instant.now());
                c.setStatus(seed.status());
                c.setIssueChannel(seed.issueChannel());
                c.setCreatedAt(Instant.now());
                c.setUpdatedAt(Instant.now());
                couponRepository.save(c);
                created++;
            } else if (repairIfDrifted(seed)) {
                repaired++;
            }
        }
        if (repaired > 0) {
            log.info("Mixue test coupons: repaired {} coupon(s)", repaired);
        }
        return created;
    }

    /** 种子券已存在但渠道/积分与定义不一致时幂等修正（如生日券误标为积分商城）。 */
    private boolean repairIfDrifted(SeedCoupon seed) {
        return couponRepository.findByTitle(seed.title())
                .filter(c -> c.getIssueChannel() != seed.issueChannel()
                        || c.getPointsRequired() != seed.pointsRequired()
                        || c.getStatus() != seed.status())
                .map(c -> {
                    c.setIssueChannel(seed.issueChannel());
                    c.setPointsRequired(seed.pointsRequired());
                    c.setStatus(seed.status());
                    c.setUpdatedAt(Instant.now());
                    couponRepository.save(c);
                    log.info("Repaired coupon \"{}\": channel={}, pointsRequired={}",
                            seed.title(), seed.issueChannel(), seed.pointsRequired());
                    return true;
                })
                .orElse(false);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
