package com.milktea.service.promo;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PromoGiftServiceTest {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    @Test
    void isReturnUserByCalendarDay_twoDays_notReturn() {
        Instant prev = zdt(2026, 6, 1, 23, 0);
        Instant curr = zdt(2026, 6, 3, 10, 0);
        assertThat(PromoGiftService.isReturnUserByCalendarDay(prev, curr, 3)).isFalse();
    }

    @Test
    void isReturnUserByCalendarDay_threeDays_isReturn() {
        Instant prev = zdt(2026, 6, 1, 23, 0);
        Instant curr = zdt(2026, 6, 4, 8, 0);
        assertThat(PromoGiftService.isReturnUserByCalendarDay(prev, curr, 3)).isTrue();
    }

    @Test
    void isReturnUserByCalendarDay_nullPrevious_notReturn() {
        assertThat(PromoGiftService.isReturnUserByCalendarDay(null, Instant.now(), 3)).isFalse();
    }

    @Test
    void buildReturnEventKey_format() {
        Instant prev = zdt(2026, 6, 1, 10, 0);
        assertThat(PromoGiftService.buildReturnEventKey(42L, prev)).isEqualTo("42:2026-06-01");
    }

    @Test
    void newUserEventKey_format() {
        assertThat(PromoGiftService.newUserEventKey(99L)).isEqualTo("NEW_USER:99");
    }

    private static Instant zdt(int year, int month, int day, int hour, int minute) {
        return ZonedDateTime.of(year, month, day, hour, minute, 0, 0, SHANGHAI).toInstant();
    }
}
