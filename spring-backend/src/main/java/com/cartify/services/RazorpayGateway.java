package com.cartify.services;

import com.cartify.exceptions.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RazorpayGateway {
    private final String key;
    private final String secret;
    private final String webhookSecret;
    private final RestClient client;

    public RazorpayGateway(@Value("${RAZORPAY_KEY_ID:}") String key,
            @Value("${RAZORPAY_KEY_SECRET:}") String secret, @Value("${RAZORPAY_WEBHOOK_SECRET:}") String webhookSecret) {
        if ((!key.isBlank() || !secret.isBlank() || !webhookSecret.isBlank())
                && (!key.matches("rzp_test_[A-Za-z0-9]+") || secret.isBlank() || webhookSecret.isBlank())) {
            throw new IllegalArgumentException("Configure all Razorpay test credentials together");
        }
        this.key = key;
        this.secret = secret;
        this.webhookSecret = webhookSecret;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        client = RestClient.builder().baseUrl("https://api.razorpay.com/v1").requestFactory(factory)
                .defaultHeaders(headers -> headers.setBasicAuth(key, secret)).build();
    }

    boolean enabled() { return !key.isBlank(); }
    String key() { return key; }
    String secret() { return secret; }
    String webhookSecret() { return webhookSecret; }

    JsonNode create(long amount, String currency, String receipt) {
        return call(client.post().uri("/orders").body(Map.of("amount", amount, "currency", currency, "receipt", receipt)));
    }
    JsonNode payment(String payment) { return call(client.get().uri("/payments/{id}", payment)); }
    JsonNode refund(String payment, long amount, String receipt) {
        return call(client.post().uri("/payments/{id}/refund", payment)
                .header("X-Refund-Idempotency", receipt)
                .body(Map.of("amount", amount, "receipt", receipt)));
    }

    private JsonNode call(RestClient.RequestHeadersSpec<?> request) {
        try {
            var response = request.retrieve().body(JsonNode.class);
            if (response != null) return response;
        } catch (RestClientException ignored) {
            // Provider responses may contain sensitive values. Keep them out of errors and logs.
        }
        throw ApiException.unavailable("Payment provider is unavailable. Check the order status before retrying.");
    }
}
