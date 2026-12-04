package com.cartify.services;

import com.cartify.entities.Account;
import com.cartify.entities.Purchase;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.PurchaseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {
    private final PurchaseRepository purchases = mock(PurchaseRepository.class);
    private final RazorpayGateway gateway = mock(RazorpayGateway.class);
    private final JdbcTemplate database = mock(JdbcTemplate.class);
    private final ObjectMapper json = new ObjectMapper();
    private final PaymentService service = new PaymentService(purchases, gateway, database, json);
    private final Purchase order = new Purchase();
    private final String secret = UUID.randomUUID().toString();

    @BeforeEach void setup() {
        order.id = UUID.randomUUID();
        order.account = new Account();
        order.account.id = UUID.randomUUID();
        order.totalPrice = new BigDecimal("10.25");
        order.paymentMethod = "card";
        when(purchases.lock(order.id)).thenReturn(Optional.of(order));
        when(gateway.enabled()).thenReturn(true);
        when(gateway.key()).thenReturn("rzp_test_example");
        when(gateway.secret()).thenReturn(secret);
        when(gateway.webhookSecret()).thenReturn(secret);
    }

    @Test void reusesProviderOrderAndChecksOwnership() throws Exception {
        when(gateway.create(1025, "USD", order.id.toString()))
                .thenReturn(json.readTree("{\"id\":\"order_A\",\"amount\":1025,\"currency\":\"USD\"}"));
        assertThrows(ApiException.class, () -> service.start(order.id, UUID.randomUUID()));
        assertEquals(service.start(order.id, order.account.id), service.start(order.id, order.account.id));
        verify(gateway, times(1)).create(1025, "USD", order.id.toString());
    }

    @Test void rejectsForgedSignatureAndWrongAmountBeforeCapture() throws Exception {
        order.gatewayOrderId = "order_A";
        assertThrows(ApiException.class, () -> service.confirm(order.id, order.account.id, "pay_A", "0".repeat(64)));
        verify(gateway, never()).payment(any());
        String signature = sign("order_A|pay_A");
        when(gateway.payment("pay_A")).thenReturn(json.readTree(payment("captured", 1000)));
        assertThrows(ApiException.class, () -> service.confirm(order.id, order.account.id, "pay_A", signature));
        when(gateway.payment("pay_A")).thenReturn(json.readTree(payment("authorized", 1025)));
        assertEquals("pending", service.confirm(order.id, order.account.id, "pay_A", signature).get("status"));
        when(gateway.payment("pay_A")).thenReturn(json.readTree(payment("captured", 1025)));
        assertEquals("paid", service.confirm(order.id, order.account.id, "pay_A", signature).get("status"));
    }

    @Test void deduplicatesEventsAndKeepsCaptureAfterLateFailure() throws Exception {
        order.gatewayOrderId = "order_A";
        when(purchases.lockGatewayOrder("order_A")).thenReturn(Optional.of(order));
        String statement = "insert into payment_events(event_id) values (?) on conflict do nothing";
        when(database.update(statement, "evt1")).thenReturn(1, 0);
        when(database.update(statement, "evt2")).thenReturn(1);
        String captured = event("captured");
        assertThrows(ApiException.class, () -> service.webhook("evt1", "0".repeat(64), bytes(captured)));
        service.webhook("evt1", sign(captured), bytes(captured));
        service.webhook("evt1", sign(captured), bytes(captured));
        verify(purchases, times(1)).lockGatewayOrder("order_A");
        String failed = event("failed");
        service.webhook("evt2", sign(failed), bytes(failed));
        assertEquals("paid", order.paymentStatus);
    }

    @Test void refundRetryReturnsStoredResult() throws Exception {
        order.status = "cancelled";
        order.paymentStatus = "paid";
        order.gatewayPaymentId = "pay_A";
        when(gateway.refund("pay_A", 1025, order.id.toString())).thenReturn(json.readTree(
                "{\"id\":\"rfnd_A\",\"payment_id\":\"pay_A\",\"amount\":1025,\"status\":\"pending\"}"));
        assertEquals("refund_pending", service.refund(order.id).get("status"));
        assertEquals("refund_pending", service.refund(order.id).get("status"));
        verify(gateway, times(1)).refund("pay_A", 1025, order.id.toString());
    }

    private String event(String state) {
        return "{\"event\":\"payment." + state + "\",\"payload\":{\"payment\":{\"entity\":" + payment(state, 1025) + "}}}";
    }
    private String payment(String state, int amount) {
        return "{\"id\":\"pay_A\",\"order_id\":\"order_A\",\"amount\":" + amount
                + ",\"currency\":\"USD\",\"status\":\"" + state + "\"}";
    }
    private byte[] bytes(String body) { return body.getBytes(StandardCharsets.UTF_8); }
    private String sign(String body) throws Exception {
        var mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(bytes(secret), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(bytes(body)));
    }
}
