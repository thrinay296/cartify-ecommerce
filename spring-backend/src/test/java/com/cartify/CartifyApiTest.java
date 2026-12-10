package com.cartify;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.security.SecureRandom;
import com.cartify.services.ReservationExpiry;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.cartify.utils.Values.object;

@SpringBootTest
@AutoConfigureMockMvc
class CartifyApiTest {
    private static final String ADMIN_EMAIL = UUID.randomUUID() + "@example.test";
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final Map<String, Object> ADDRESS = object("fullName", "Test Buyer", "phone", "12345",
            "line1", "Test Street", "city", "Test City", "state", "Test State", "postalCode", "123456", "country", "India");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired ReservationExpiry expiry;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        String url = System.getenv("CARTIFY_TEST_JDBC_URL");
        if (url == null) {
            var postgres = new PostgreSQLContainer("postgres:16");
            postgres.start();
            properties.add("spring.datasource.url", postgres::getJdbcUrl);
            properties.add("spring.datasource.username", postgres::getUsername);
            properties.add("spring.datasource.password", postgres::getPassword);
        } else {
            properties.add("spring.datasource.url", () -> url);
            properties.add("spring.datasource.username", () -> System.getenv("CARTIFY_TEST_DB_USER"));
            properties.add("spring.datasource.password", () -> System.getenv("CARTIFY_TEST_DB_PASSWORD"));
        }
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);
        properties.add("cartify.jwt-secret", () -> Base64.getEncoder().encodeToString(secret));
        properties.add("cartify.admin-email", () -> ADMIN_EMAIL);
        properties.add("cartify.admin-password", () -> PASSWORD);
    }

    @Test
    void unstartedOnlineReservationsExpireOnceAndProviderOrdersAreKept() throws Exception {
        String admin = admin();
        String buyer = customer();
        String category = id(call("POST", "/api/categories", admin,
                object("name", "expiry-" + UUID.randomUUID()), 201));
        String item = product(admin, category, "Reservation stock", 3);
        String unstarted = id(call("POST", "/api/orders", buyer, checkout(item, 1, null), 201));
        String started = id(call("POST", "/api/orders", buyer, checkout(item, 1, null), 201));
        for (String order : List.of(unstarted, started)) {
            db.update("update purchases set payment_method = 'card', created_at = now() - interval '1 hour' where id = ?",
                    UUID.fromString(order));
        }
        db.update("update purchases set gateway_order_id = ? where id = ?", "order_" + started.replace("-", ""),
                UUID.fromString(started));
        expiry.expireUnstartedPayments();
        expiry.expireUnstartedPayments();
        var cancelled = call("GET", "/api/orders/" + unstarted, buyer, null, 200);
        assertEquals("cancelled", cancelled.path("status").asText());
        assertEquals(2, cancelled.path("status_history").size());
        assertEquals("pending", call("GET", "/api/orders/" + started, buyer, null, 200).path("status").asText());
        assertEquals(2, stock(item));
    }

    @Test
    void profilesAndSavedAddressesArePrivateAndWritable() throws Exception {
        String owner = customer();
        String other = customer();
        assertEquals("Updated Shopper", call("PUT", "/api/auth/me", owner,
                object("name", "Updated Shopper"), 200).path("name").asText());
        assertEquals("Customer", call("GET", "/api/auth/me", other, null, 200).path("name").asText());
        call("PUT", "/api/auth/me", owner, object("name", " "), 400);
        call("GET", "/api/addresses", null, null, 401);
        call("POST", "/api/addresses", owner, object("city", "Test City"), 400);
        var saved = call("POST", "/api/addresses", owner, ADDRESS, 201);
        String addressId = saved.path("id").asText();
        assertFalse(addressId.isBlank());
        String path = "/api/addresses/" + addressId;
        assertEquals(0, call("GET", "/api/addresses", other, null, 200).size());
        call("PUT", path, other, ADDRESS, 404);
        call("DELETE", path, other, null, 404);
        var updated = new LinkedHashMap<>(ADDRESS);
        updated.put("line2", "Unit 4");
        call("PUT", path, owner, updated, 200);
        var owned = call("GET", "/api/addresses", owner, null, 200);
        assertEquals("Unit 4", owned.get(0).path("address").path("line2").asText());
        call("DELETE", path, owner, null, 204);
        assertEquals(0, call("GET", "/api/addresses", owner, null, 200).size());
    }

    @Test
    void storefrontAndOpenApiAreServed() throws Exception {
        call("GET", "/api/products/invalid-id", null, null, 400);
        var page = mvc.perform(MockMvcRequestBuilders.get("/index.html")).andReturn().getResponse();
        assertEquals(200, page.getStatus());
        assertTrue(page.getContentAsString().contains("Cartify"));
        assertTrue(call("GET", "/v3/api-docs", null, null, 200).path("paths").has("/api/orders"));
        assertEquals("ok", call("GET", "/api/health", null, null, 200).path("status").asText());
    }

    @Test
    void customerAndAdminCompleteCatalogueCheckoutDeliveryAndReturn() throws Exception {
        String admin = admin();
        String email = UUID.randomUUID() + "@example.test";
        JsonNode user = call("POST", "/api/auth/register", null,
                object("name", "Buyer", "email", email, "password", PASSWORD, "role", "admin"), 201);
        String buyer = token(user);
        assertEquals("customer", user.path("role").asText());
        assertFalse(user.has("passwordHash"));
        String hash = db.queryForObject("select password_hash from accounts where email = ?", String.class, email);
        assertNotEquals(PASSWORD, hash);
        assertTrue(hash.startsWith("$2"));
        call("GET", "/api/auth/me", buyer, null, 200);
        call("GET", "/api/auth/me", "bogus", null, 401);
        call("GET", "/api/orders", buyer, null, 403);
        call("POST", "/api/auth/login", null, object("email", email, "password", "incorrect"), 401);

        String label = "catalog-" + UUID.randomUUID();
        String category = id(call("POST", "/api/categories", admin, object("name", label), 201));
        String storefrontCategories = "/api/categories?withActiveProducts=true";
        assertFalse(call("GET", storefrontCategories, null, null, 200).toString().contains(category));
        String product = product(admin, category, label + " item", 2);
        assertTrue(call("GET", storefrontCategories, null, null, 200).toString().contains(category));
        assertEquals(1, call("GET", "/api/products?category=" + category + "&search=" + label
                + "&minPrice=10&maxPrice=11&sort=price_desc&limit=1", null, null, 200).path("total").asInt());
        call("POST", "/api/reviews", buyer, object("product", product, "rating", 5, "comment", "Good"), 201);
        call("POST", "/api/reviews", buyer, object("product", product, "rating", 1), 409);
        assertEquals(5, call("GET", "/api/products/" + product, null, null, 200).path("rating").asInt());

        var items = List.of(object("product", product, "quantity", 2));
        call("PUT", "/api/cart", buyer, object("items", items), 200);
        assertEquals(2, call("GET", "/api/cart", buyer, null, 200).path("items").get(0).path("quantity").asInt());
        String code = "SAVE" + UUID.randomUUID().toString().replace("-", "");
        call("POST", "/api/coupons", admin, object("code", code, "discountType", "flat", "discountValue", 3, "usageLimit", 1), 201);
        assertEquals(3, call("POST", "/api/coupons/validate", buyer, object("code", code, "orderTotal", 20), 200)
                .path("discountAmount").asInt());

        JsonNode placed = call("POST", "/api/orders", buyer,
                object("items", items, "shippingAddress", ADDRESS, "couponCode", code, "paymentMethod", "cod"), 201);
        assertEquals(22.99, placed.path("totalPrice").asDouble(), 0.001);
        assertEquals("pending", placed.path("payment").path("status").asText());
        assertEquals(0, stock(product));
        assertEquals(0, call("GET", "/api/cart", buyer, null, 200).path("items").size());
        call("POST", "/api/coupons/validate", buyer, object("code", code, "orderTotal", 20), 409);
        String order = id(placed);
        String item = id(placed.path("order_items").get(0));
        assertEquals(order, id(call("GET", "/api/orders/mine", buyer, null, 200).get(0)));
        call("GET", "/api/orders/" + order, customer(), null, 403);
        call("POST", "/api/returns", buyer, object("order", order, "orderItemId", item, "reason", "Defective"), 409);
        call("PUT", "/api/orders/" + order + "/status", admin, object("status", "delivered"), 409);
        for (String status : List.of("processing", "shipped", "delivered")) {
            call("PUT", "/api/orders/" + order + "/status", admin, object("status", status), 200);
        }
        assertEquals(4, call("GET", "/api/orders/" + order, buyer, null, 200).path("status_history").size());
        call("POST", "/api/returns", buyer, object("order", order, "orderItemId", UUID.randomUUID(), "reason", "Wrong item"), 404);
        var input = object("order", order, "orderItemId", item, "reason", "Defective");
        String request = id(call("POST", "/api/returns", buyer, input, 201));
        call("POST", "/api/returns", buyer, input, 409);
        call("PUT", "/api/returns/" + request, buyer, object("status", "approved"), 403);
        call("PUT", "/api/returns/" + request, admin, object("status", "approved"), 200);
        call("PUT", "/api/returns/" + request, admin, object("status", "refunded"), 200);
        call("PUT", "/api/returns/" + request, admin, object("status", "refunded"), 200);
        assertEquals(2, stock(product));
        assertEquals(3, call("GET", "/api/products/" + product + "/stock-log", admin, null, 200).size());
        call("DELETE", "/api/products/" + product, admin, null, 200);
        assertFalse(call("GET", storefrontCategories, null, null, 200).toString().contains(category));
        assertTrue(call("GET", "/api/categories", admin, null, 200).toString().contains(category));
        call("GET", "/api/products/" + product, null, null, 404);
        call("GET", "/api/orders/" + order, buyer, null, 200);
    }

    @Test
    void transactionRollsBackStockAndRejectsInvalidQuantity() throws Exception {
        String admin = admin();
        String buyer = customer();
        String category = id(call("POST", "/api/categories", admin, object("name", "rollback-" + UUID.randomUUID()), 201));
        String product = product(admin, category, "rollback item", 2);
        call("POST", "/api/orders", buyer, checkout(product, 0, null), 400);
        call("POST", "/api/orders", buyer, checkout(product, 1, "DOES-NOT-EXIST"), 404);
        assertEquals(2, stock(product));
        assertEquals(1, call("GET", "/api/products/" + product + "/stock-log", admin, null, 200).size());
        assertEquals(0, call("GET", "/api/orders/mine", buyer, null, 200).size());
    }

    @Test
    void concurrentCustomersCannotOversellAndCancellationRestocksOnce() throws Exception {
        String admin = admin();
        String category = id(call("POST", "/api/categories", admin, object("name", "lock-" + UUID.randomUUID()), 201));
        String product = product(admin, category, "last item", 1);
        String first = customer();
        String second = customer();
        CountDownLatch start = new CountDownLatch(1);
        try (var threads = Executors.newFixedThreadPool(2)) {
            var one = threads.submit(() -> { start.await(); return status("POST", "/api/orders", first, checkout(product, 1, null)); });
            var two = threads.submit(() -> { start.await(); return status("POST", "/api/orders", second, checkout(product, 1, null)); });
            start.countDown();
            int firstStatus = one.get(15, TimeUnit.SECONDS);
            int secondStatus = two.get(15, TimeUnit.SECONDS);
            assertEquals(Set.of(201, 409), new HashSet<>(List.of(firstStatus, secondStatus)));
            String winner = firstStatus == 201 ? first : second;
            String order = id(call("GET", "/api/orders/mine", winner, null, 200).get(0));
            for (int i = 0; i < 2; i++) call("PUT", "/api/orders/" + order + "/status", admin, object("status", "cancelled"), 200);
        }
        assertEquals(1, stock(product));
    }

    @Test
    void customerCancellationChecksOwnershipAndRestocksOnce() throws Exception {
        String admin = admin();
        String buyer = customer();
        String category = id(call("POST", "/api/categories", admin,
                object("name", "cancel-" + UUID.randomUUID()), 201));
        String product = product(admin, category, "Cancellation item", 1);
        String order = id(call("POST", "/api/orders", buyer, checkout(product, 1, null), 201));
        String cancel = "/api/orders/" + order + "/cancel";
        call("PUT", cancel, customer(), null, 403);
        assertEquals(0, stock(product));
        for (int attempt = 0; attempt < 2; attempt++) {
            var cancelled = call("PUT", cancel, buyer, null, 200);
            assertEquals("cancelled", cancelled.path("status").asText());
            assertEquals(2, cancelled.path("status_history").size());
        }
        assertEquals(1, stock(product));
    }

    @Test
    void overlappingBasketsWithReversedItemOrderCannotOversell() throws Exception {
        String admin = admin();
        String category = id(call("POST", "/api/categories", admin,
                object("name", "basket-" + UUID.randomUUID()), 201));
        String scarce = product(admin, category, "Last unit", 1);
        String shared = product(admin, category, "Shared item", 2);
        var basket = new LinkedHashMap<>(checkout(scarce, 1, null));
        var lines = List.of(object("product", scarce, "quantity", 1),
                object("product", shared, "quantity", 1));
        basket.put("items", lines);
        var reversed = new LinkedHashMap<>(basket);
        reversed.put("items", lines.reversed());
        String first = customer();
        String second = customer();
        var start = new CountDownLatch(1);
        try (var threads = Executors.newFixedThreadPool(2)) {
            var one = threads.submit(() -> {
                start.await();
                return status("POST", "/api/orders", first, basket);
            });
            var two = threads.submit(() -> {
                start.await();
                return status("POST", "/api/orders", second, reversed);
            });
            start.countDown();
            assertEquals(Set.of(201, 409), Set.copyOf(List.of(
                    one.get(10, TimeUnit.SECONDS), two.get(10, TimeUnit.SECONDS))));
        }
        assertEquals(0, stock(scarce));
        assertEquals(1, stock(shared));
        assertEquals(1, call("GET", "/api/orders/mine", first, null, 200).size()
                + call("GET", "/api/orders/mine", second, null, 200).size());
    }

    @Test
    void repeatedCheckoutKeyCreatesOnePurchaseAndReservesStockOnce() throws Exception {
        String admin = admin();
        String buyer = customer();
        String category = id(call("POST", "/api/categories", admin,
                object("name", "replay-" + UUID.randomUUID()), 201));
        String product = product(admin, category, "Replay item", 2);
        String body = json.writeValueAsString(checkout(product, 1, null));
        String key = UUID.randomUUID().toString();
        String firstId = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            var response = mvc.perform(MockMvcRequestBuilders.post("/api/orders")
                    .header("Authorization", "Bearer " + buyer).header("Idempotency-Key", key)
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse();
            assertEquals(201, response.getStatus());
            String currentId = id(json.readTree(response.getContentAsString()));
            if (firstId == null) firstId = currentId;
            else assertEquals(firstId, currentId);
        }
        assertEquals(1, stock(product));
        assertEquals(1, call("GET", "/api/orders/mine", buyer, null, 200).size());
        assertFalse(call("GET", "/api/payments/options", null, null, 200).path("online").asBoolean());
        call("GET", "/ready", null, null, 200);
    }

    private Map<String, Object> checkout(String product, int quantity, String coupon) {
        return object("items", List.of(object("product", product, "quantity", quantity)),
                "shippingAddress", ADDRESS, "couponCode", coupon);
    }

    private int stock(String product) throws Exception {
        return call("GET", "/api/products/" + product, null, null, 200).path("stock").asInt();
    }

    private String product(String admin, String category, String name, int stock) throws Exception {
        return id(call("POST", "/api/products", admin, object("category", category, "name", name, "price", 10, "stock", stock), 201));
    }

    private String admin() throws Exception {
        return token(call("POST", "/api/auth/login", null, object("email", ADMIN_EMAIL, "password", PASSWORD), 200));
    }

    private String customer() throws Exception {
        return token(call("POST", "/api/auth/register", null,
                object("name", "Customer", "email", UUID.randomUUID() + "@example.test", "password", PASSWORD), 201));
    }

    private String id(JsonNode result) { return result.path("_id").asText(); }
    private String token(JsonNode result) { return result.path("token").asText(); }

    private int status(String method, String path, String token, Object body) throws Exception {
        return request(method, path, token, body).getStatus();
    }

    private JsonNode call(String method, String path, String token, Object body, int expected) throws Exception {
        var response = request(method, path, token, body);
        assertEquals(expected, response.getStatus(), () -> method + " " + path + " returned " + response.getStatus());
        return json.readTree(response.getContentAsString());
    }

    private org.springframework.mock.web.MockHttpServletResponse request(String method, String path, String token, Object body)
            throws Exception {
        var request = MockMvcRequestBuilders.request(org.springframework.http.HttpMethod.valueOf(method), path);
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(request).andReturn().getResponse();
    }
}
