package com.milktea.service;

import com.milktea.config.SmsProperties;
import com.milktea.domain.Role;
import com.milktea.domain.User;
import com.milktea.repository.UserRepository;
import com.milktea.service.sms.SmsCodeStore;
import com.milktea.service.sms.SmsSender;
import com.milktea.web.dto.LoginResponse;
import com.milktea.web.dto.UserBriefDto;
import com.milktea.web.error.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SmsAuthServiceTest {

    private static final String PHONE = "13800138000";
    private static final String CODE = "123456";

    @Mock
    private SmsProperties properties;
    @Mock
    private SmsCodeStore smsCodeStore;
    @Mock
    private SmsSender smsSender;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuthService authService;
    @Mock
    private UserPointService userPointService;

    @InjectMocks
    private SmsAuthService smsAuthService;

    @BeforeEach
    void setUp() {
        SmsProperties.Dev dev = new SmsProperties.Dev();
        dev.setFixedCode(CODE);
        when(properties.getDev()).thenReturn(dev);
        when(properties.isDevMode()).thenReturn(true);
        when(properties.getSendInterval()).thenReturn(Duration.ofSeconds(60));
        when(properties.getDailySendLimit()).thenReturn(10);
        when(properties.getCodeTtl()).thenReturn(Duration.ofMinutes(5));
        when(properties.getMaxVerifyFails()).thenReturn(5);
        when(properties.getVerifyLockDuration()).thenReturn(Duration.ofMinutes(15));
        when(properties.getCodeLength()).thenReturn(6);
    }

    @Test
    void sendLoginCode_success() {
        when(smsCodeStore.isLocked(PHONE)).thenReturn(false);
        when(smsCodeStore.tryAcquireSendSlot(eq(PHONE), any())).thenReturn(true);
        when(smsCodeStore.incrementDailySendCount(PHONE, 10)).thenReturn(true);

        smsAuthService.sendLoginCode(PHONE);

        verify(smsCodeStore).saveCode(eq(PHONE), eq(CODE), any());
        verify(smsSender).sendLoginCode(PHONE, CODE);
    }

    @Test
    void sendLoginCode_tooFrequent() {
        when(smsCodeStore.isLocked(PHONE)).thenReturn(false);
        when(smsCodeStore.tryAcquireSendSlot(eq(PHONE), any())).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> smsAuthService.sendLoginCode(PHONE));
        assertEquals(429, ex.getStatus().value());
        verify(smsSender, never()).sendLoginCode(anyString(), anyString());
    }

    @Test
    void loginBySms_newUser_autoRegister() {
        when(smsCodeStore.isLocked(PHONE)).thenReturn(false);
        when(smsCodeStore.getAndDeleteCode(PHONE)).thenReturn(Optional.of(CODE));
        when(userRepository.findFetchedForLoginByPhone(PHONE)).thenReturn(Optional.empty());
        when(userRepository.existsByUsername("u_" + PHONE)).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        LoginResponse expected = new LoginResponse("token", new UserBriefDto(1L, "u_" + PHONE, "CUSTOMER", null));
        when(authService.issueLoginResponse(any(User.class))).thenReturn(expected);

        LoginResponse result = smsAuthService.loginBySms(PHONE, CODE);

        assertEquals("token", result.token());
        verify(userPointService).initializeForNewUser(1L);
        verify(smsCodeStore).clearFailCount(PHONE);
    }

    @Test
    void loginBySms_wrongCode_incrementsFailCount() {
        when(smsCodeStore.isLocked(PHONE)).thenReturn(false);
        when(smsCodeStore.getAndDeleteCode(PHONE)).thenReturn(Optional.of("000000"));

        ApiException ex = assertThrows(ApiException.class, () -> smsAuthService.loginBySms(PHONE, CODE));
        assertEquals(400, ex.getStatus().value());
        verify(smsCodeStore).incrementFailCount(eq(PHONE), anyInt(), any());
    }

    @Test
    void loginBySms_nonCustomer_forbidden() {
        User admin = new User();
        admin.setId(2L);
        admin.setUsername("admin");
        admin.setRole(Role.ADMIN_HQ);
        when(smsCodeStore.isLocked(PHONE)).thenReturn(false);
        when(smsCodeStore.getAndDeleteCode(PHONE)).thenReturn(Optional.of(CODE));
        when(userRepository.findFetchedForLoginByPhone(PHONE)).thenReturn(Optional.of(admin));

        ApiException ex = assertThrows(ApiException.class, () -> smsAuthService.loginBySms(PHONE, CODE));
        assertEquals(403, ex.getStatus().value());
    }
}
