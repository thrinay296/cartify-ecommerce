create index purchases_unstarted_reservations on purchases (created_at, id)
    where status = 'pending' and payment_method <> 'cod'
        and payment_status = 'pending' and gateway_order_id is null;
