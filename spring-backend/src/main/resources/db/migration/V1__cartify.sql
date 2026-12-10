create table accounts (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    name text not null,
    email text not null unique check (email = lower(email)),
    password_hash text not null,
    role text not null check (role in ('customer','admin'))
);

create table categories (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    name text not null unique,
    slug text not null unique,
    description text not null,
    image text not null
);

create table products (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    name text not null,
    description text not null,
    price numeric(12,2) not null check (price >= 0),
    compare_at_price numeric(12,2) check (compare_at_price >= 0),
    category_id uuid not null references categories(id),
    stock integer not null check (stock >= 0),
    rating numeric(4,2) not null check (rating between 0 and 5),
    num_reviews bigint not null check (num_reviews >= 0),
    featured boolean not null,
    active boolean not null
);

create table stock_logs (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    product_id uuid not null references products(id),
    quantity_change integer not null check (quantity_change <> 0),
    reason text not null
);

create table coupons (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    code text not null unique,
    discount_type text not null check (discount_type in ('flat','percentage')),
    discount_value numeric(12,2) not null check (discount_value > 0),
    min_order_amount numeric(12,2) not null check (min_order_amount >= 0),
    expires_at timestamptz,
    active boolean not null,
    usage_limit integer check (usage_limit > 0),
    times_used integer not null check (times_used >= 0),
    check (discount_type = 'flat' or discount_value <= 100)
);

create table cart_items (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    account_id uuid not null references accounts(id),
    product_id uuid not null references products(id),
    quantity integer not null check (quantity > 0),
    unique (account_id, product_id)
);

create table purchases (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    account_id uuid not null references accounts(id),
    full_name text not null,
    phone text not null,
    line1 text not null,
    line2 text,
    city text not null,
    state text not null,
    postal_code text not null,
    country text not null,
    coupon_code text,
    discount_amount numeric(17,2) not null check (discount_amount >= 0),
    items_price numeric(17,2) not null check (items_price >= 0),
    shipping_price numeric(17,2) not null check (shipping_price >= 0),
    total_price numeric(17,2) not null check (total_price >= 0),
    payment_method text not null check (payment_method in ('cod','card','upi')),
    status text not null check (status in ('pending','processing','shipped','delivered','cancelled'))
);

create table order_items (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    purchase_id uuid not null references purchases(id),
    product_id uuid not null references products(id),
    name text not null,
    image text not null,
    price numeric(12,2) not null check (price >= 0),
    quantity integer not null check (quantity > 0)
);

create table order_statuses (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    purchase_id uuid not null references purchases(id),
    status text not null check (status in ('pending','processing','shipped','delivered','cancelled')),
    note text not null
);

create table return_requests (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    order_item_id uuid not null unique references order_items(id),
    reason text not null,
    comment text not null,
    status text not null check (status in ('pending','approved','rejected','refunded'))
);

create table reviews (
    id uuid primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    product_id uuid not null references products(id),
    account_id uuid not null references accounts(id),
    rating integer not null check (rating between 1 and 5),
    comment text not null,
    unique (product_id, account_id)
);

create table product_images (
    product_id uuid not null references products(id),
    position integer not null check (position >= 0),
    image text not null,
    primary key (product_id, position)
);

create index products_catalog on products (active, created_at desc, id);
create index products_category on products (category_id);
create index purchases_account_history on purchases (account_id, created_at desc);
create index order_items_purchase on order_items (purchase_id);
create index order_statuses_purchase on order_statuses (purchase_id);
create index return_requests_status on return_requests (status, created_at desc);
create index stock_logs_product on stock_logs (product_id, created_at desc);
