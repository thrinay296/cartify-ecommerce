package com.cartify.services;

import com.cartify.dto.Requests.*;
import com.cartify.dto.Views;
import com.cartify.entities.*;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.PurchaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static com.cartify.utils.Values.text;

@Service
@Transactional(readOnly = true)
public class OrderService {
    private static final BigDecimal FREE_SHIPPING = new BigDecimal("55.00");
    private static final BigDecimal SHIPPING_FEE = new BigDecimal("5.99");
    private static final Map<String, Set<String>> NEXT = Map.of(
            "pending", Set.of("processing", "cancelled"),
            "processing", Set.of("shipped", "cancelled"),
            "shipped", Set.of("delivered"),
            "delivered", Set.of(), "cancelled", Set.of());

    private final PurchaseRepository purchases;
    private final CatalogService catalog;
    private final CouponService coupons;
    private final CartService cart;
    private final PaymentService payments;

    public OrderService(PurchaseRepository purchases, CatalogService catalog, CouponService coupons, CartService cart, PaymentService payments) {
        this.purchases = purchases;
        this.catalog = catalog;
        this.coupons = coupons;
        this.cart = cart;
        this.payments = payments;
    }

    @Transactional
    public Map<String, Object> place(UUID account, UUID checkoutKey, Checkout input) {
        var lines = CartService.uniqueLines(input.items());
        Purchase purchase = new Purchase();
        purchase.paymentMethod = input.paymentMethod() == null ? "cod" : input.paymentMethod();
        if (!"cod".equals(purchase.paymentMethod) && !payments.enabled()) {
            throw ApiException.unavailable("Razorpay test checkout is disabled");
        }
        purchase.account = cart.lockAccount(account);
        if (checkoutKey != null) {
            var existing = purchases.findByAccountIdAndCheckoutKey(account, checkoutKey);
            if (existing.isPresent()) return Views.order(existing.get(), false);
        }
        purchase.checkoutKey = checkoutKey;
        purchase.itemsPrice = BigDecimal.ZERO;
        for (Line line : lines.values()) {
            Product product = catalog.lockedProduct(line.product());
            if (!product.active) throw ApiException.missing("Product");
            if (product.stock < line.quantity()) throw ApiException.conflict("Insufficient product stock");
            OrderItem item = new OrderItem();
            item.purchase = purchase;
            item.product = product;
            item.name = product.name;
            item.image = Views.firstImage(product);
            item.price = product.price;
            item.quantity = line.quantity();
            purchase.items.add(item);
            purchase.itemsPrice = purchase.itemsPrice.add(item.price.multiply(BigDecimal.valueOf(item.quantity)));
            catalog.changeStock(product, -item.quantity, "sale");
        }
        var applied = coupons.redeem(input.couponCode(), purchase.itemsPrice);
        purchase.couponCode = applied.code();
        purchase.discountAmount = applied.amount();
        purchase.shippingPrice = purchase.itemsPrice.compareTo(FREE_SHIPPING) >= 0 ? BigDecimal.ZERO : SHIPPING_FEE;
        purchase.totalPrice = purchase.itemsPrice.subtract(purchase.discountAmount).add(purchase.shippingPrice);
        purchase.shippingAddress = AddressService.address(input.shippingAddress());
        addHistory(purchase, "Order placed");
        purchases.saveAndFlush(purchase);
        cart.clear(account);
        return Views.order(purchase, false);
    }

    public List<Map<String, Object>> mine(UUID account) {
        return purchases.findByAccountIdOrderByCreatedAtDesc(account).stream().map(p -> Views.order(p, false)).toList();
    }

    public List<Map<String, Object>> all() {
        return purchases.findAllByOrderByCreatedAtDesc().stream().map(p -> Views.order(p, true)).toList();
    }

    public Map<String, Object> get(UUID id, UUID account, boolean admin) {
        Purchase purchase = purchases.findById(id).orElseThrow(() -> ApiException.missing("Order"));
        if (!admin && !purchase.account.id.equals(account)) throw ApiException.forbidden();
        return Views.order(purchase, admin);
    }

    @Transactional
    public Map<String, Object> transition(UUID id, Status input) {
        return transition(lock(id), input, true);
    }

    @Transactional
    public Map<String, Object> cancel(UUID id, UUID account) {
        Purchase purchase = lock(id);
        if (!purchase.account.id.equals(account)) throw ApiException.forbidden();
        if (!"cod".equals(purchase.paymentMethod)
                || !Set.of("pending", "cancelled").contains(purchase.status)) {
            throw ApiException.conflict("Only pending cash-on-delivery orders can be cancelled here");
        }
        return transition(purchase, new Status("cancelled", "Cancelled by customer"), false);
    }

    @Transactional
    public void expireUnstartedPayment(UUID id, Instant cutoff) {
        purchases.lock(id).ifPresent(purchase -> {
            if ("pending".equals(purchase.status) && !"cod".equals(purchase.paymentMethod)
                    && "pending".equals(purchase.paymentStatus) && purchase.gatewayOrderId == null
                    && purchase.createdAt.isBefore(cutoff)) {
                transition(purchase, new Status("cancelled", "Payment was not started before the reservation expired"), false);
            }
        });
    }

    private Map<String, Object> transition(Purchase purchase, Status input, boolean admin) {
        if (purchase.status.equals(input.status())) return Views.order(purchase, admin);
        if (!NEXT.get(purchase.status).contains(input.status())) throw ApiException.conflict("Invalid order status transition");
        if (!"cancelled".equals(input.status()) && !"cod".equals(purchase.paymentMethod)
                && !"paid".equals(purchase.paymentStatus)) {
            throw ApiException.conflict("Online payment must be captured before fulfillment");
        }
        if ("cancelled".equals(input.status())) {
            if (!"cod".equals(purchase.paymentMethod) && purchase.gatewayPaymentId == null) {
                purchase.paymentStatus = "cancelled";
            }
            var sorted = purchase.items.stream().sorted(Comparator.comparing(i -> i.product.id)).toList();
            for (OrderItem item : sorted) {
                catalog.changeStock(catalog.lockedProduct(item.product.id), item.quantity, "order-cancelled");
            }
        }
        purchase.status = input.status();
        addHistory(purchase, text(input.note()));
        purchases.flush();
        return Views.order(purchase, admin);
    }

    Purchase lock(UUID id) { return purchases.lock(id).orElseThrow(() -> ApiException.missing("Order")); }

    private void addHistory(Purchase purchase, String note) {
        OrderStatus entry = new OrderStatus();
        entry.purchase = purchase;
        entry.status = purchase.status;
        entry.note = note;
        purchase.history.add(entry);
    }
}
