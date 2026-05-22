package com.milktea.service;

import com.milktea.domain.ReportPeriod;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

public final class ReportPeriodBounds {

    public static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter ANCHOR_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private ReportPeriodBounds() {
    }

    public record Bounds(
            Instant start,
            Instant end,
            LocalDate periodStart,
            LocalDate periodEnd
    ) {}

    public static Bounds resolve(ReportPeriod period, LocalDate anchor) {
        return switch (period) {
            case DAY -> {
                Instant start = anchor.atStartOfDay(SHANGHAI).toInstant();
                Instant end = anchor.plusDays(1).atStartOfDay(SHANGHAI).toInstant();
                yield new Bounds(start, end, anchor, anchor);
            }
            case WEEK -> {
                LocalDate monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                Instant start = monday.atStartOfDay(SHANGHAI).toInstant();
                Instant end = monday.plusWeeks(1).atStartOfDay(SHANGHAI).toInstant();
                yield new Bounds(start, end, monday, monday.plusDays(6));
            }
            case MONTH -> {
                LocalDate first = anchor.withDayOfMonth(1);
                Instant start = first.atStartOfDay(SHANGHAI).toInstant();
                Instant end = first.plusMonths(1).atStartOfDay(SHANGHAI).toInstant();
                yield new Bounds(start, end, first, first.plusMonths(1).minusDays(1));
            }
        };
    }

    /** 周期 Key 锚点：日=当日，周=周一，月=月初。 */
    public static LocalDate periodAnchor(ReportPeriod period, LocalDate dateInPeriod) {
        return switch (period) {
            case DAY -> dateInPeriod;
            case WEEK -> dateInPeriod.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> dateInPeriod.withDayOfMonth(1);
        };
    }

    public static String formatAnchor(LocalDate anchor) {
        return anchor.format(ANCHOR_FORMAT);
    }
}
