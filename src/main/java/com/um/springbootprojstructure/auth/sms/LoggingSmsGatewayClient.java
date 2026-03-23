package com.um.springbootprojstructure.auth.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingSmsGatewayClient implements SmsGatewayClient {

    private static final Logger log = LoggerFactory.getLogger(LoggingSmsGatewayClient.class);

    @Override
    public void sendMessage(String toPhoneNumber, String message) {
        log.info("SMS gateway (mock): to={}, message={}", toPhoneNumber, message);
    }
}

