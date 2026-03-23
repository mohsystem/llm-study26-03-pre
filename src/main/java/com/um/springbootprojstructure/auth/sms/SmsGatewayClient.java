package com.um.springbootprojstructure.auth.sms;

public interface SmsGatewayClient {
    void sendMessage(String toPhoneNumber, String message);
}

