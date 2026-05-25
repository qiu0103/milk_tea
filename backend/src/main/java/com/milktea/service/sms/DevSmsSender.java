package com.milktea.service.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "milktea.sms", name = "provider", havingValue = "dev", matchIfMissing = true)
public class DevSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(DevSmsSender.class);

    @Override
    public void sendLoginCode(String phone, String code) {
        String masked = phone.length() >= 4 ? "****" + phone.substring(phone.length() - 4) : "****";
        log.info("dev-mode SMS login code sent to {}", masked);
    }
}
