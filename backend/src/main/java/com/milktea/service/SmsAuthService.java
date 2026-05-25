package com.milktea.service;

import com.milktea.config.SmsProperties;
import com.milktea.domain.Role;
import com.milktea.domain.User;
import com.milktea.repository.UserRepository;
import com.milktea.service.sms.SmsCodeStore;
import com.milktea.service.sms.SmsSender;
import com.milktea.util.PhoneValidator;
import com.milktea.web.dto.LoginResponse;
import com.milktea.web.error.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

@Service
@ConditionalOnProperty(prefix = "milktea.sms", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SmsAuthService {

    private static final String USERNAME_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";

    private final SmsProperties properties;
    private final SmsCodeStore smsCodeStore;
    private final SmsSender smsSender;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final UserPointService userPointService;

    public SmsAuthService(
            SmsProperties properties,
            SmsCodeStore smsCodeStore,
            SmsSender smsSender,
            UserRepository userRepository,
            AuthService authService,
            UserPointService userPointService
    ) {
        this.properties = properties;
        this.smsCodeStore = smsCodeStore;
        this.smsSender = smsSender;
        this.userRepository = userRepository;
        this.authService = authService;
        this.userPointService = userPointService;
    }

    public void sendLoginCode(String phone) {
        String normalized = PhoneValidator.normalizeAndValidate(phone);
        if (smsCodeStore.isLocked(normalized)) {
            throw ApiException.tooManyRequests("验证失败次数过多，请稍后再试");
        }
        if (!smsCodeStore.tryAcquireSendSlot(normalized, properties.getSendInterval())) {
            throw ApiException.tooManyRequests("发送过于频繁，请 60 秒后再试");
        }
        if (!smsCodeStore.incrementDailySendCount(normalized, properties.getDailySendLimit())) {
            throw ApiException.tooManyRequests("今日验证码发送次数已达上限");
        }
        String code = generateCode();
        smsCodeStore.saveCode(normalized, code, properties.getCodeTtl());
        smsSender.sendLoginCode(normalized, code);
    }

    @Transactional
    public LoginResponse loginBySms(String phone, String code) {
        String normalized = PhoneValidator.normalizeAndValidate(phone);
        if (smsCodeStore.isLocked(normalized)) {
            throw ApiException.tooManyRequests("验证失败次数过多，请稍后再试");
        }
        String submitted = code == null ? "" : code.trim();
        String stored = smsCodeStore.getAndDeleteCode(normalized).orElse("");
        if (!codesMatch(stored, submitted)) {
            smsCodeStore.incrementFailCount(
                    normalized,
                    properties.getMaxVerifyFails(),
                    properties.getVerifyLockDuration()
            );
            throw ApiException.badRequest("验证码错误或已过期");
        }
        smsCodeStore.clearFailCount(normalized);
        User user = userRepository.findFetchedForLoginByPhone(normalized)
                .map(u -> {
                    if (u.getRole() != Role.CUSTOMER) {
                        throw ApiException.forbidden("该手机号不可用于顾客登录");
                    }
                    return u;
                })
                .orElseGet(() -> createCustomerByPhone(normalized));
        return authService.issueLoginResponse(user);
    }

    private User createCustomerByPhone(String phone) {
        User u = new User();
        u.setPhone(phone);
        u.setUsername(generateUniqueUsername(phone));
        u.setPasswordHash(null);
        u.setRole(Role.CUSTOMER);
        userRepository.save(u);
        userPointService.initializeForNewUser(u.getId());
        return u;
    }

    private String generateUniqueUsername(String phone) {
        String candidate = "u_" + phone;
        if (!userRepository.existsByUsername(candidate)) {
            return candidate;
        }
        SecureRandom random = new SecureRandom();
        for (int i = 0; i < 5; i++) {
            candidate = "u_" + phone + "_" + randomSuffix(random, 4);
            if (!userRepository.existsByUsername(candidate)) {
                return candidate;
            }
        }
        throw ApiException.internalError("用户名生成失败，请稍后重试");
    }

    private static String randomSuffix(SecureRandom random, int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(USERNAME_CHARS.charAt(random.nextInt(USERNAME_CHARS.length())));
        }
        return sb.toString();
    }

    private String generateCode() {
        if (properties.isDevMode()) {
            return properties.getDev().getFixedCode();
        }
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(properties.getCodeLength());
        for (int i = 0; i < properties.getCodeLength(); i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private static boolean codesMatch(String stored, String submitted) {
        if (stored.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8)
        );
    }
}
