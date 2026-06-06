package com.milktea.service;

import com.milktea.config.CouponProperties;
import com.milktea.domain.Coupon;
import com.milktea.domain.User;
import com.milktea.domain.UserCoupon;
import com.milktea.domain.UserCouponStatus;
import com.milktea.repository.UserCouponRepository;
import com.milktea.service.coupon.CouponSettlementMetrics;
import com.milktea.service.coupon.EligibleCouponCache;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class OrderCouponServiceTest {

    @Mock
    private UserCouponRepository userCouponRepository;

    private OrderCouponService service;

    @BeforeEach
    void setUp() {
        CouponProperties props = new CouponProperties();
        props.setEligibleCacheTtlSeconds(0);
        service = new OrderCouponService(
                userCouponRepository,
                new EligibleCouponCache(props),
                new CouponSettlementMetrics(new SimpleMeterRegistry())
        );
    }

    @Test
    void computePricing_noCoupon() {
        var p = service.computePricing(new BigDecimal("25.00"), null);
        assertThat(p.couponDiscount()).isEqualByComparingTo("0");
        assertThat(p.payableAmount()).isEqualByComparingTo("25.00");
        assertThat(p.selectedUserCouponId()).isNull();
    }

    @Test
    void computePricing_partialDiscount() {
        var uc = coupon(1L, "5.00", Instant.parse("2026-01-01T00:00:00Z"));
        var p = service.computePricing(new BigDecimal("25.00"), uc);
        assertThat(p.couponDiscount()).isEqualByComparingTo("5.00");
        assertThat(p.payableAmount()).isEqualByComparingTo("20.00");
    }

    @Test
    void computePricing_fullDiscountAllowsZeroPayable() {
        var uc = coupon(1L, "10.00", Instant.parse("2026-01-01T00:00:00Z"));
        var p = service.computePricing(new BigDecimal("8.00"), uc);
        assertThat(p.couponDiscount()).isEqualByComparingTo("8.00");
        assertThat(p.payableAmount()).isEqualByComparingTo("0");
    }

    @Test
    void pickBest_prefersHigherDeduct() {
        var a = coupon(1L, "3.00", Instant.parse("2026-01-01T00:00:00Z"));
        var b = coupon(2L, "5.00", Instant.parse("2026-01-02T00:00:00Z"));
        assertThat(service.pickBest(List.of(a, b)).getId()).isEqualTo(2L);
    }

    @Test
    void pickBest_tieBreaksByEarlierObtainedAt() {
        var earlier = coupon(2L, "5.00", Instant.parse("2026-01-01T00:00:00Z"));
        var later = coupon(1L, "5.00", Instant.parse("2026-01-02T00:00:00Z"));
        assertThat(service.pickBest(List.of(later, earlier)).getId()).isEqualTo(2L);
    }

    @Test
    void pickBest_tieBreaksBySmallerId() {
        var a = coupon(2L, "5.00", Instant.parse("2026-01-01T00:00:00Z"));
        var b = coupon(1L, "5.00", Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(service.pickBest(List.of(a, b)).getId()).isEqualTo(1L);
    }

    private static UserCoupon coupon(long id, String deduct, Instant obtainedAt) {
        UserCoupon uc = new UserCoupon();
        uc.setUser(new User());
        Coupon c = new Coupon();
        c.setTitle("测试券");
        uc.setCoupon(c);
        uc.setStatus(UserCouponStatus.UNUSED);
        uc.setDeductAmountSnapshot(new BigDecimal(deduct));
        uc.setValidUntilSnapshot(LocalDate.of(2099, 12, 31));
        uc.setObtainedAt(obtainedAt);
        try {
            var idField = UserCoupon.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(uc, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        return uc;
    }
}
