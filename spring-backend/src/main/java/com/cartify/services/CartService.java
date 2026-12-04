package com.cartify.services;

import com.cartify.dto.Requests.Line;
import com.cartify.dto.Views;
import com.cartify.entities.*;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static com.cartify.utils.Values.object;

@Service
public class CartService {
    private final CartItemRepository items;
    private final AccountRepository accounts;
    private final CatalogService catalog;

    public CartService(CartItemRepository items, AccountRepository accounts, CatalogService catalog) {
        this.items = items;
        this.accounts = accounts;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(UUID account) {
        return object("user", account, "items", items.findByAccountIdOrderByCreatedAtAsc(account).stream()
                .filter(item -> item.product.active).map(Views::cartItem).toList());
    }

    @Transactional
    public Map<String, Object> replace(UUID account, List<Line> lines) {
        Account owner = lockAccount(account);
        items.clear(account);
        List<CartItem> saved = new ArrayList<>();
        for (Line line : uniqueLines(lines).values()) {
            Product product = catalog.activeProduct(line.product());
            CartItem item = new CartItem();
            item.account = owner;
            item.product = product;
            item.quantity = line.quantity();
            saved.add(items.save(item));
        }
        return object("user", account, "items", saved.stream().map(Views::cartItem).toList());
    }

    @Transactional
    public void clear(UUID account) {
        lockAccount(account);
        items.clear(account);
    }

    Account lockAccount(UUID account) {
        return accounts.lock(account).orElseThrow(() -> ApiException.missing("Account"));
    }

    static SortedMap<UUID, Line> uniqueLines(List<Line> lines) {
        SortedMap<UUID, Line> ordered = new TreeMap<>();
        for (Line line : lines) {
            if (ordered.putIfAbsent(line.product(), line) != null) throw ApiException.bad("Duplicate product in items");
        }
        return ordered;
    }
}
