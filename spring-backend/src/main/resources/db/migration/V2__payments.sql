alter table purchases add column payment_status text not null default 'pending'
    check (payment_status in ('pending','failed','paid','cancelled','refund_pending','refunded'));
alter table purchases add column gateway_order_id text unique;
alter table purchases add column gateway_payment_id text unique;
alter table purchases add column gateway_refund_id text unique;
create table payment_events (
    event_id text primary key,
    received_at timestamptz not null default now()
);

alter table purchases add column checkout_key uuid;
alter table purchases add unique (account_id, checkout_key);
