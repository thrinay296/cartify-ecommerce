package com.cartify.services;

import com.cartify.entities.Purchase;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.PurchaseRepository;
import com.cartify.security.PaymentSignature;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private static final String CURRENCY = "USD";
    private final PurchaseRepository purchases;
    private final RazorpayGateway gateway;
    private final JdbcTemplate database;
    private final ObjectMapper json;

    public PaymentService(PurchaseRepository purchases, RazorpayGateway gateway, JdbcTemplate database, ObjectMapper json) {
        this.purchases = purchases;
        this.gateway = gateway;
        this.database = database;
        this.json = json;
    }

    public boolean enabled() { return gateway.enabled(); }

    @Transactional
    public Map<String, Object> start(UUID id, UUID account) {
        enabledOrThrow();
        Purchase order = owner(id, account);
        if (!"pending".equals(order.status) || "cod".equals(order.paymentMethod)
                || !("pending".equals(order.paymentStatus) || "failed".equals(order.paymentStatus))) {
            throw ApiException.conflict("This order cannot accept online payment");
        }
        long amount = minor(order);
        if (order.gatewayOrderId == null) {
            JsonNode remote = gateway.create(amount, CURRENCY, order.id.toString());
            String remoteId = remote.path("id").asText();
            if (!remoteId.matches("order_[A-Za-z0-9]+") || remote.path("amount").asLong(-1) != amount
                    || !CURRENCY.equals(remote.path("currency").asText())) {
                throw ApiException.unavailable("Payment provider returned an invalid order");
            }
            order.gatewayOrderId = remoteId;
        }
        return Map.of("key", gateway.key(), "orderId", order.gatewayOrderId, "amount", amount, "currency", CURRENCY);
    }

    @Transactional
    public Map<String, String> confirm(UUID id, UUID account, String payment, String signature) {
        enabledOrThrow();
        Purchase order = owner(id, account);
        if (order.gatewayOrderId == null || !payment.matches("pay_[A-Za-z0-9]+")
                || !PaymentSignature.matches(gateway.secret(),
                        (order.gatewayOrderId + "|" + payment).getBytes(StandardCharsets.UTF_8), signature)) {
            throw ApiException.bad("Invalid payment signature");
        }
        JsonNode remote = gateway.payment(payment);
        if (!payment.equals(remote.path("id").asText())) throw ApiException.conflict("Payment reference mismatch");
        applyPayment(order, remote);
        return Map.of("status", order.paymentStatus);
    }

    @Transactional
    public void webhook(String eventId, String signature, byte[] body) {
        enabledOrThrow();
        if (eventId == null || !eventId.matches("[A-Za-z0-9_:-]{1,160}") || body.length > 131072
                || !PaymentSignature.matches(gateway.webhookSecret(), body, signature)) {
            throw ApiException.bad("Invalid webhook signature or identity");
        }
        JsonNode event;
        try {
            event = json.readTree(body);
        } catch (JacksonException invalid) {
            throw ApiException.bad("Invalid webhook JSON");
        }
        if (event == null) throw ApiException.bad("Invalid webhook JSON");
        int inserted = database.update("insert into payment_events(event_id) values (?) on conflict do nothing", eventId);
        if (inserted == 0) return;

        String type = event.path("event").asText();
        if ("payment.captured".equals(type) || "payment.failed".equals(type) || "payment.authorized".equals(type)) {
            JsonNode payment = event.path("payload").path("payment").path("entity");
            purchases.lockGatewayOrder(payment.path("order_id").asText()).ifPresent(order -> applyPayment(order, payment));
        }
        if ("refund.processed".equals(type) || "refund.failed".equals(type)) {
            JsonNode refund = event.path("payload").path("refund").path("entity");
            purchases.lockGatewayPayment(refund.path("payment_id").asText()).ifPresent(order -> applyRefund(order, refund));
        }
    }

    @Transactional
    public Map<String, String> refund(UUID id) {
        enabledOrThrow();
        Purchase order = purchases.lock(id).orElseThrow(() -> ApiException.missing("Order"));
        if (!"cancelled".equals(order.status) || order.gatewayPaymentId == null) {
            throw ApiException.conflict("A full refund requires a cancelled order with a captured payment");
        }
        if ("refund_pending".equals(order.paymentStatus) || "refunded".equals(order.paymentStatus)) {
            return Map.of("status", order.paymentStatus);
        }
        if (!"paid".equals(order.paymentStatus)) throw ApiException.conflict("Payment cannot be refunded");
        applyRefund(order, gateway.refund(order.gatewayPaymentId, minor(order), order.id.toString()));
        return Map.of("status", order.paymentStatus);
    }

    private void applyPayment(Purchase order, JsonNode payment) {
        String id = payment.path("id").asText();
        if (order.gatewayOrderId == null || !order.gatewayOrderId.equals(payment.path("order_id").asText())
                || !id.matches("pay_[A-Za-z0-9]+") || payment.path("amount").asLong(-1) != minor(order)
                || !CURRENCY.equals(payment.path("currency").asText())) {
            throw ApiException.conflict("Payment does not match the stored order");
        }
        if (order.gatewayPaymentId != null) {
            if ("captured".equals(payment.path("status").asText()) && !order.gatewayPaymentId.equals(id)) {
                throw ApiException.conflict("Another payment was captured for this order");
            }
            return;
        }
        switch (payment.path("status").asText()) {
            case "captured" -> {
                order.gatewayPaymentId = id;
                order.paymentStatus = "paid";
            }
            case "failed" -> {
                if (!"cancelled".equals(order.status)) order.paymentStatus = "failed";
            }
            default -> { /* Authorization is not capture. */ }
        }
    }

    private void applyRefund(Purchase order, JsonNode refund) {
        String id = refund.path("id").asText();
        if (!id.matches("rfnd_[A-Za-z0-9]+") || order.gatewayPaymentId == null
                || !order.gatewayPaymentId.equals(refund.path("payment_id").asText())
                || refund.path("amount").asLong(-1) != minor(order)) {
            throw ApiException.conflict("Refund does not match the captured payment");
        }
        if ("refunded".equals(order.paymentStatus)) return;
        switch (refund.path("status").asText()) {
            case "processed" -> order.paymentStatus = "refunded";
            case "pending" -> order.paymentStatus = "refund_pending";
            case "failed" -> order.paymentStatus = "paid";
            default -> throw ApiException.conflict("Unrecognized refund status");
        }
        order.gatewayRefundId = id;
    }

    private Purchase owner(UUID id, UUID account) {
        Purchase order = purchases.lock(id).orElseThrow(() -> ApiException.missing("Order"));
        if (!order.account.id.equals(account)) throw ApiException.forbidden();
        return order;
    }

    private long minor(Purchase order) { return order.totalPrice.movePointRight(2).longValueExact(); }

    private void enabledOrThrow() {
        if (!enabled()) throw ApiException.unavailable("Razorpay test checkout is disabled");
    }
}
