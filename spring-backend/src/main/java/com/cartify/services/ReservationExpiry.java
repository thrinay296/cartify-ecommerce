package com.cartify.services;

import com.cartify.repositories.PurchaseRepository;
import java.time.Duration;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpiry {
    private static final Duration RESERVATION_WINDOW = Duration.ofMinutes(30);
    private final PurchaseRepository purchases;
    private final OrderService orders;

    public ReservationExpiry(PurchaseRepository purchases, OrderService orders) {
        this.purchases = purchases;
        this.orders = orders;
    }

    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    public void expireUnstartedPayments() {
        Instant cutoff = Instant.now().minus(RESERVATION_WINDOW);
        for (var id : purchases.findUnstartedReservations(cutoff, PageRequest.of(0, 50))) {
            orders.expireUnstartedPayment(id, cutoff);
        }
    }
}
