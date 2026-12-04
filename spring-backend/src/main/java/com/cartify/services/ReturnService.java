package com.cartify.services;

import com.cartify.dto.Requests.ReturnInput;
import com.cartify.dto.Views;
import com.cartify.entities.*;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.ReturnRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static com.cartify.utils.Values.text;

@Service
@Transactional(readOnly = true)
public class ReturnService {
    private static final Map<String, Set<String>> NEXT = Map.of(
            "pending", Set.of("approved", "rejected"),
            "approved", Set.of("refunded"),
            "rejected", Set.of(), "refunded", Set.of());

    private final ReturnRequestRepository returns;
    private final OrderService orders;
    private final CatalogService catalog;

    public ReturnService(ReturnRequestRepository returns, OrderService orders, CatalogService catalog) {
        this.returns = returns;
        this.orders = orders;
        this.catalog = catalog;
    }

    @Transactional
    public Map<String, Object> request(UUID account, ReturnInput input) {
        Purchase purchase = orders.lock(input.order());
        if (!purchase.account.id.equals(account)) throw ApiException.forbidden();
        if (!"delivered".equals(purchase.status)) throw ApiException.conflict("Only delivered items can be returned");
        OrderItem item = purchase.items.stream().filter(i -> i.id.equals(input.orderItemId())).findFirst()
                .orElseThrow(() -> ApiException.missing("Order item"));
        ReturnRequest request = new ReturnRequest();
        request.orderItem = item;
        request.reason = input.reason().strip();
        request.comment = text(input.comment());
        return Views.returnRequest(returns.saveAndFlush(request), false);
    }

    public List<Map<String, Object>> mine(UUID account) {
        return returns.findByOrderItemPurchaseAccountIdOrderByCreatedAtDesc(account).stream()
                .map(r -> Views.returnRequest(r, false)).toList();
    }

    public List<Map<String, Object>> all(String status) {
        if (!status.isBlank() && !NEXT.containsKey(status)) throw ApiException.bad("Unknown return status");
        var results = status.isBlank() ? returns.findAllByOrderByCreatedAtDesc() : returns.findByStatusOrderByCreatedAtDesc(status);
        return results.stream().map(r -> Views.returnRequest(r, true)).toList();
    }

    @Transactional
    public Map<String, Object> transition(UUID id, String status) {
        ReturnRequest request = returns.lock(id).orElseThrow(() -> ApiException.missing("Return"));
        if (request.status.equals(status)) return Views.returnRequest(request, true);
        if (!NEXT.get(request.status).contains(status)) throw ApiException.conflict("Invalid return status transition");
        if ("refunded".equals(status)) {
            OrderItem item = request.orderItem;
            if (item.purchase.gatewayPaymentId != null) {
                throw ApiException.conflict("Online per-item refunds require provider reconciliation");
            }
            catalog.changeStock(catalog.lockedProduct(item.product.id), item.quantity, "return");
        }
        request.status = status;
        returns.flush();
        return Views.returnRequest(request, true);
    }
}
