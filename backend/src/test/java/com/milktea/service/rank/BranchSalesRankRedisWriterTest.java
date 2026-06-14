package com.milktea.service.rank;

import com.milktea.config.BranchSalesRankProperties;
import com.milktea.repository.ShopOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchSalesRankRedisWriterTest {

    private static final Instant PAID_AT = Instant.parse("2026-06-14T08:00:00Z");

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private ShopOrderRepository shopOrderRepository;
    @Mock
    private BranchSalesRankLuaScripts luaScripts;

    private BranchSalesRankProperties properties;
    private BranchSalesRankRedisWriter writer;

    @BeforeEach
    void setUp() {
        properties = new BranchSalesRankProperties();
        properties.setEnabled(true);
        properties.setLuaRetryMax(0);
        writer = new BranchSalesRankRedisWriter(properties, redis, shopOrderRepository, luaScripts);
    }

    @Test
    void applyPaidOrder_snapshot_invokesLuaOnce() {
        when(luaScripts.applyDelta(
                eq(redis),
                anyString(),
                anyLong(),
                eq("42"),
                eq(1),
                eq(1500L),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyLong(),
                anyLong(),
                anyLong()
        )).thenReturn(1L);

        BranchSalesRankOrderSnapshot snapshot = new BranchSalesRankOrderSnapshot(
                100L, PAID_AT, 42L, new BigDecimal("15.00"), false);

        writer.applyPaidOrder(snapshot);

        verify(luaScripts).applyDelta(
                eq(redis),
                eq("milktea:rank:branch:evt:100:PAID"),
                anyLong(),
                eq("42"),
                eq(1),
                eq(1500L),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyLong(),
                anyLong(),
                anyLong()
        );
    }

    @Test
    void applyPaidOrder_branchDeleted_skipsLua() {
        BranchSalesRankOrderSnapshot snapshot = new BranchSalesRankOrderSnapshot(
                100L, PAID_AT, 42L, new BigDecimal("15.00"), true);

        writer.applyPaidOrder(snapshot);

        verify(luaScripts, never()).applyDelta(
                any(), anyString(), anyLong(), anyString(), anyInt(), anyLong(),
                anyString(), anyString(), anyString(), anyString(), anyString(), anyString(),
                anyLong(), anyLong(), anyLong());
    }

    @Test
    void applyCancelledAfterPay_snapshot_usesNegativeDelta() {
        when(luaScripts.applyDelta(
                eq(redis),
                anyString(),
                anyLong(),
                eq("42"),
                eq(-1),
                eq(-1500L),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyLong(),
                anyLong(),
                anyLong()
        )).thenReturn(1L);

        BranchSalesRankOrderSnapshot snapshot = new BranchSalesRankOrderSnapshot(
                100L, PAID_AT, 42L, new BigDecimal("15.00"), false);

        writer.applyCancelledAfterPay(snapshot);

        verify(luaScripts).applyDelta(
                eq(redis),
                eq("milktea:rank:branch:evt:100:CANCELLED"),
                anyLong(),
                eq("42"),
                eq(-1),
                eq(-1500L),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyLong(),
                anyLong(),
                anyLong()
        );
    }

    @Test
    void applyPaidOrder_luaFailure_retriesThenWarns() {
        properties.setLuaRetryMax(2);
        when(luaScripts.applyDelta(
                any(), anyString(), anyLong(), anyString(), anyInt(), anyLong(),
                anyString(), anyString(), anyString(), anyString(), anyString(), anyString(),
                anyLong(), anyLong(), anyLong()
        )).thenThrow(new RuntimeException("redis down"));

        BranchSalesRankOrderSnapshot snapshot = new BranchSalesRankOrderSnapshot(
                100L, PAID_AT, 42L, new BigDecimal("15.00"), false);

        writer.applyPaidOrder(snapshot);

        verify(luaScripts, times(3)).applyDelta(
                any(), anyString(), anyLong(), anyString(), anyInt(), anyLong(),
                anyString(), anyString(), anyString(), anyString(), anyString(), anyString(),
                anyLong(), anyLong(), anyLong());
    }
}
