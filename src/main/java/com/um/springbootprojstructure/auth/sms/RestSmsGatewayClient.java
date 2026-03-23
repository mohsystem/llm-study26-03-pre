package com.um.springbootprojstructure.auth.sms;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
@Primary
@ConditionalOnProperty(prefix = "mfa.gateway", name = "base-url")
public class RestSmsGatewayClient implements SmsGatewayClient {

    private final RestClient restClient;
    private final String sendPath;

    public RestSmsGatewayClient(
            RestClient.Builder builder,
            @Value("${mfa.gateway.base-url}") String baseUrl,
            @Value("${mfa.gateway.send-path:/sms/send}") String sendPath
    ) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.sendPath = sendPath;
    }

    @Override
    public void sendMessage(String toPhoneNumber, String message) {
        restClient.post()
                .uri(sendPath)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("to", toPhoneNumber, "message", message))
                .retrieve()
                .toBodilessEntity();
    }
}

