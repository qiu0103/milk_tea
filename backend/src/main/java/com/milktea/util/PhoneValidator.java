package com.milktea.util;

import com.milktea.web.error.ApiException;

import java.util.regex.Pattern;

public final class PhoneValidator {

    private static final Pattern MAINLAND_PHONE = Pattern.compile("^1[3-9]\\d{9}$");

    private PhoneValidator() {
    }

    public static String normalizeAndValidate(String phone) {
        if (phone == null) {
            throw ApiException.unprocessable("手机号格式不正确");
        }
        String normalized = phone.trim();
        if (!MAINLAND_PHONE.matcher(normalized).matches()) {
            throw ApiException.unprocessable("手机号格式不正确");
        }
        return normalized;
    }
}
