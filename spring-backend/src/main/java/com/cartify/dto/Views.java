package com.cartify.dto;

import com.cartify.entities.*;
import java.util.List;
import java.util.Map;
import static com.cartify.utils.Values.object;

public final class Views {
    private Views() {}

    public static Map<String, Object> category(Category value) {
        return object("_id", value.id, "name", value.name, "slug", value.slug,
                "description", value.description, "image", value.image);
    }

    public static Map<String, Object> product(Product value) {
        return object("_id", value.id, "name", value.name, "description", value.description,
                "price", value.price, "compareAtPrice", value.compareAtPrice, "category", category(value.category),
                "images", List.copyOf(value.images), "stock", value.stock, "rating", value.rating,
                "numReviews", value.numReviews, "isFeatured", value.featured, "isActive", value.active,
                "createdAt", value.createdAt, "updatedAt", value.updatedAt);
    }

    public static String firstImage(Product value) {
        return value.images.isEmpty() ? "" : value.images.getFirst();
    }

    public static Map<String, Object> coupon(Coupon value) {
        return object("_id", value.id, "code", value.code, "discountType", value.discountType,
                "discountValue", value.discountValue, "minOrderAmount", value.minOrderAmount,
                "expiresAt", value.expiresAt, "isActive", value.active,
                "usageLimit", value.usageLimit, "timesUsed", value.timesUsed);
    }

    public static Map<String, Object> cartItem(CartItem value) {
        Product product = value.product;
        return object("product", product.id, "name", product.name, "price", product.price,
                "image", firstImage(product), "quantity", value.quantity);
    }

    public static Map<String, Object> order(Purchase value, boolean admin) {
        Object user = admin ? object("_id", value.account.id, "name", value.account.name,
                "email", value.account.email) : value.account.id;
        return object("_id", value.id, "user", user, "shippingAddress", value.shippingAddress,
                "coupon", object("code", value.couponCode, "discountAmount", value.discountAmount),
                "itemsPrice", value.itemsPrice, "shippingPrice", value.shippingPrice, "totalPrice", value.totalPrice,
                "payment", object("method", value.paymentMethod, "status", value.paymentStatus, "transactionId", value.gatewayPaymentId),
                "status", value.status, "createdAt", value.createdAt, "updatedAt", value.updatedAt,
                "order_items", value.items.stream().map(i -> object("_id", i.id, "product", i.product.id,
                        "name", i.name, "image", i.image, "price", i.price, "quantity", i.quantity)).toList(),
                "status_history", value.history.stream().map(h -> object("status", h.status, "note", h.note,
                        "date", h.createdAt)).toList());
    }

    public static Map<String, Object> returnRequest(ReturnRequest value, boolean admin) {
        Purchase purchase = value.orderItem.purchase;
        Object user = admin ? object("_id", purchase.account.id, "name", purchase.account.name,
                "email", purchase.account.email) : purchase.account.id;
        return object("_id", value.id, "order", object("_id", purchase.id), "orderItemId", value.orderItem.id,
                "user", user, "reason", value.reason, "comment", value.comment, "status", value.status,
                "createdAt", value.createdAt, "updatedAt", value.updatedAt);
    }

    public static Map<String, Object> review(Review value) {
        return object("_id", value.id, "product", value.product.id, "user", value.account.id,
                "userName", value.account.name, "rating", value.rating, "comment", value.comment,
                "createdAt", value.createdAt);
    }
}
