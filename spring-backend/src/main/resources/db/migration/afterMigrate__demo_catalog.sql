-- The isolated preview opts in to synthetic catalog records.
do $catalog$
begin
    if not cast('${seedDemo}' as boolean) then
        return;
    end if;

    insert into categories (id, created_at, updated_at, name, slug, description, image)
    values
        ('ca710000-0000-4000-8000-000000000001', now(), now(), 'Workspace', 'workspace',
         'Accessories for a home office or study desk.', ''),
        ('ca710000-0000-4000-8000-000000000002', now(), now(), 'Travel', 'travel',
         'Everyday essentials for commuting and short trips.', '')
    on conflict do nothing;

    with demo(id, name, description, price, slug, stock) as (
        values
            ('ca710000-0000-4000-8000-000000000011'::uuid, 'Folding Laptop Stand',
             'Adjustable aluminum stand with silicone grips for laptops up to 16 inches.', 34.90, 'workspace', 18),
            ('ca710000-0000-4000-8000-000000000012'::uuid, 'Felt Desk Mat',
             'A charcoal felt desk mat with room for a keyboard, mouse, and notebook.', 19.50, 'workspace', 24),
            ('ca710000-0000-4000-8000-000000000013'::uuid, 'Insulated Travel Bottle',
             'A 600 ml stainless steel bottle with a double-wall body and a screw cap.', 24.00, 'travel', 30),
            ('ca710000-0000-4000-8000-000000000014'::uuid, 'Canvas Weekender',
             'A 32 L canvas overnight bag with an internal zip pocket and a shoulder strap.', 58.00, 'travel', 12)
    ), inserted as (
        insert into products (id, created_at, updated_at, name, description, price, category_id,
                              stock, rating, num_reviews, featured, active)
        select demo.id, now(), now(), demo.name, demo.description, demo.price, categories.id,
               demo.stock, 0, 0, true, true
        from demo join categories on categories.slug = demo.slug
        on conflict (id) do nothing
        returning id, stock
    )
    insert into stock_logs (id, created_at, updated_at, product_id, quantity_change, reason)
    select gen_random_uuid(), now(), now(), id, stock, 'demo-catalog' from inserted;
end
$catalog$;

