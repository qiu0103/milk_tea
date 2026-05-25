package com.milktea.web;

import com.milktea.config.SmsProperties;
import com.milktea.service.SmsAuthService;
import com.milktea.web.dto.LoginResponse;
import com.milktea.web.dto.SmsLoginRequest;
import com.milktea.web.dto.SmsMetaDto;
import com.milktea.web.dto.SmsSendRequest;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/sms")
@ConditionalOnProperty(prefix = "milktea.sms", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SmsAuthController {

    private final SmsAuthService smsAuthService;
    private final SmsProperties smsProperties;

    public SmsAuthController(SmsAuthService smsAuthService, SmsProperties smsProperties) {
        this.smsAuthService = smsAuthService;
        this.smsProperties = smsProperties;
    }

    @GetMapping("/meta")
    public SmsMetaDto meta() {
        return new SmsMetaDto(smsProperties.isDevMode());
    }

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendSms(@Valid @RequestBody SmsSendRequest req) {
        smsAuthService.sendLoginCode(req.phone());
    }

    @PostMapping("/login")
    public LoginResponse loginBySms(@Valid @RequestBody SmsLoginRequest req) {
        return smsAuthService.loginBySms(req.phone(), req.code());
    }
}
