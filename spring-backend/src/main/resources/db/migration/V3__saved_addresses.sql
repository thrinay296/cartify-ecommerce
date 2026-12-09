create table saved_addresses (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    account_id uuid not null references accounts(id) on delete cascade,
    full_name text not null,
    phone text not null,
    line1 text not null,
    line2 text,
    city text not null,
    state text not null,
    postal_code text not null,
    country text not null
);

create index saved_addresses_account on saved_addresses (account_id, created_at);
