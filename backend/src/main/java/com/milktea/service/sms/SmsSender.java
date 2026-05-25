package com.milktea.service.sms;

public interface SmsSender {

    void sendLoginCode(String phone, String code);
}
