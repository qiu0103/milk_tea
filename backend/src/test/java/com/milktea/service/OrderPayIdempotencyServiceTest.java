package com.milktea.service;

import com.milktea.config.IdempotencyProperties;
import com.milktea.domain.Role;
import com.milktea.security.AuthUser;
import com.milktea.service.idempotency.PayIdempotencyBeginResult;
import com.milktea.service.idempotency.PayIdempotencyStore;
import com.milktea.service.idempotency.PayIdempotencyToken;
import com.milktea.web.dto.PayResultDto;
import com.milktea.web.error.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderPayIdempotencyServiceTest {

    private static final AuthUser CUSTOMER = new AuthUser(7L, "u1", Role.CUSTOMER, null);

    @Mock
    private IdempotencyProperties properties;
    @Mock
    private PayIdempotencyStore store;
    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderPayIdempotencyService service;

    @BeforeEach
    void setUp() {
        when(properties.getKeyPrefix()).thenReturn("milktea:idem:");
    }

    @Test
    void pay_disabled_delegatesToPayCore() {
        when(properties.isEnabled()).thenReturn(false);
        PayResultDto expected = new PayResultDto(1L, "NO1", "PAID", false);
        when(orderService.payCore(CUSTOMER, 1L)).thenReturn(expected);

        PayResultDto result = service.pay(CUSTOMER, 1L);

        assertSame(expected, result);
        verify(store, never()).tryBegin(any());
    }

    @Test
    void pay_replay_returnsCachedWithoutPayCore() {
        when(properties.isEnabled()).thenReturn(true);
        PayResultDto cached = new PayResultDto(2L, "NO2", "PAID", true);
        when(store.tryBegin(any())).thenReturn(new PayIdempotencyBeginResult.Replay(cached));

        PayResultDto result = service.pay(CUSTOMER, 2L);

        assertEquals(cached, result);
        verify(orderService, never()).payCore(any(), any());
    }

    @Test
    void pay_inProgress_throwsConflict() {
        when(properties.isEnabled()).thenReturn(true);
        when(store.tryBegin(any())).thenReturn(new PayIdempotencyBeginResult.InProgress());

        ApiException ex = assertThrows(ApiException.class, () -> service.pay(CUSTOMER, 3L));

        assertEquals("支付处理中，请稍后重试", ex.getMessage());
        verify(orderService, never()).payCore(any(), any());
    }

    @Test
    void pay_acquired_delegatesAndCompletes() {
        when(properties.isEnabled()).thenReturn(true);
        when(store.tryBegin(any())).thenReturn(new PayIdempotencyBeginResult.Acquired());
        PayResultDto expected = new PayResultDto(4L, "NO4", "PAID", false);
        when(orderService.payCore(CUSTOMER, 4L)).thenReturn(expected);

        PayResultDto result = service.pay(CUSTOMER, 4L);

        assertEquals(expected, result);
        ArgumentCaptor<PayIdempotencyToken> tokenCaptor = ArgumentCaptor.forClass(PayIdempotencyToken.class);
        verify(store).complete(tokenCaptor.capture(), org.mockito.Mockito.eq(expected));
        assertEquals("milktea:idem:pay:7:4", tokenCaptor.getValue().redisKey());
    }
}
