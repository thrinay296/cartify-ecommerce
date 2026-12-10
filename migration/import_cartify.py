"""Import offline mongoexport JSON files into an initialized Cartify database."""
import argparse
import json
import os
import re
import sys
from collections import defaultdict
from decimal import Decimal
from pathlib import Path
from uuid import UUID, uuid5

NAMESPACE = UUID("cf22ecf4-eb55-4eac-9c5c-27e011c5ed3e")
COLLECTIONS = ("users", "categories", "products", "coupons", "orders", "carts", "reviews", "returns")
COLUMNS = {
    "accounts": "id created_at updated_at name email password_hash role",
    "categories": "id created_at updated_at name slug description image",
    "products": "id created_at updated_at name description price compare_at_price category_id stock rating num_reviews featured active",
    "product_images": "product_id position image",
    "stock_logs": "id created_at updated_at product_id quantity_change reason",
    "coupons": "id created_at updated_at code discount_type discount_value min_order_amount expires_at active usage_limit times_used",
    "purchases": "id created_at updated_at account_id full_name phone line1 line2 city state postal_code country coupon_code discount_amount items_price shipping_price total_price payment_method status",
    "order_items": "id created_at updated_at purchase_id product_id name image price quantity",
    "order_statuses": "id created_at updated_at purchase_id status note",
    "cart_items": "id created_at updated_at account_id product_id quantity",
    "reviews": "id created_at updated_at product_id account_id rating comment",
    "return_requests": "id created_at updated_at order_item_id reason comment status",
}
UNIQUE = {"accounts": ((4,),), "categories": ((3,), (4,)), "coupons": ((3,),),
          "reviews": ((3, 4),), "cart_items": ((3, 4),), "return_requests": ((3,),)}


def object_id(value):
    value = value.get("$oid") if isinstance(value, dict) else value
    if not isinstance(value, str) or not re.fullmatch(r"[0-9a-fA-F]{24}", value):
        raise ValueError("expected MongoDB ObjectId")
    return value.lower()


def key(collection, oid):
    return uuid5(NAMESPACE, collection + ":" + oid)


def date(value):
    if isinstance(value, dict):
        value = value["$date"]
    if isinstance(value, dict):
        from datetime import datetime, timezone
        value = datetime.fromtimestamp(int(value["$numberLong"]) / 1000, timezone.utc).isoformat()
    if not isinstance(value, str) or not value:
        raise ValueError("expected timestamp")
    from datetime import datetime
    parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
    if parsed.tzinfo is None:
        raise ValueError("timestamp requires timezone")
    return parsed


def money(value):
    if isinstance(value, dict):
        value = next(iter(value.values()))
    amount = Decimal(str(value))
    if not amount.is_finite() or amount < 0 or amount != amount.quantize(Decimal("0.01")):
        raise ValueError("invalid money precision or value")
    return amount


def load_exports(folder):
    data = {}
    for name in COLLECTIONS:
        source = (folder / (name + ".json")).read_text(encoding="utf-8-sig")
        try:
            values = json.loads(source, parse_float=Decimal)
            if isinstance(values, dict):
                values = [values]
        except json.JSONDecodeError:
            values = [json.loads(line, parse_float=Decimal) for line in source.splitlines() if line.strip()]
        if not isinstance(values, list) or any(not isinstance(row, dict) for row in values):
            raise ValueError(name + " must contain JSON objects")
        data[name] = values
    return data


def transform(source):
    ids = defaultdict(set)
    rows = {name: [] for name in COLUMNS}
    errors = []
    owners = {}

    def ref(collection, value):
        oid = object_id(value)
        if oid not in ids[collection]:
            raise ValueError("unresolved " + collection + " reference")
        return key(collection, oid)

    def append(table, *values):
        rows[table].append(values)

    for collection, docs in source.items():
        for index, doc in enumerate(docs, 1):
            try:
                oid = object_id(doc["_id"])
                if oid in ids[collection]:
                    raise ValueError("duplicate ObjectId")
                ids[collection].add(oid)
            except (KeyError, ValueError):
                errors.append(f"{collection} row {index}: missing, invalid or duplicate ObjectId")

    for collection in COLLECTIONS:
        for index, d in enumerate(source[collection], 1):
            try:
                oid = object_id(d["_id"])
                ident = key(collection, oid)
                created, updated = date(d["createdAt"]), date(d["updatedAt"])
                parent = (ident, created, updated)
                if collection == "users":
                    password = d["password"]
                    if not re.fullmatch(r"\$2[aby]\$\d{2}\$[./A-Za-z0-9]{53}", password):
                        raise ValueError("unsupported password hash")
                    append("accounts", *parent, d["name"], d["email"].strip().lower(), password, d.get("role", "customer"))
                elif collection == "categories":
                    append("categories", *parent, d["name"], d["slug"].strip().lower(), d.get("description", ""), d.get("image", ""))
                elif collection == "products":
                    compare = d.get("compareAtPrice")
                    append("products", *parent, d["name"], d.get("description", ""), money(d["price"]),
                           money(compare) if compare is not None else None, ref("categories", d["category"]),
                           d.get("stock", 0), 0, 0, d.get("isFeatured", False), d.get("isActive", True))
                    for position, image in enumerate(d.get("images", [])):
                        append("product_images", ident, position, image)
                    for position, log in enumerate(d.get("stock_logs", [])):
                        if log["change"]:
                            stamp = date(log["date"])
                            append("stock_logs", key("stock_logs", f"{oid}/{position}"), stamp, stamp, ident, log["change"], log["reason"])
                elif collection == "coupons":
                    expiry = d.get("expiresAt")
                    append("coupons", *parent, d["code"].strip().upper(), d.get("discountType", "percentage"),
                           money(d["discountValue"]), money(d.get("minOrderAmount", 0)),
                           date(expiry) if expiry else None, d.get("isActive", True), d.get("usageLimit"), d.get("timesUsed", 0))
                elif collection == "orders":
                    address = d["shippingAddress"]
                    coupon, payment = d.get("coupon") or {}, d.get("payment") or {}
                    owner = ref("users", d["user"])
                    parts = ("fullName", "phone", "line1", "line2", "city", "state", "postalCode", "country")
                    append("purchases", *parent, owner, *(address.get(p) for p in parts),
                           coupon.get("code"), money(coupon.get("discountAmount", 0)), money(d["itemsPrice"]),
                           money(d.get("shippingPrice", 0)), money(d["totalPrice"]), payment.get("method", "cod"), d.get("status", "pending"))
                    for item in d["order_items"]:
                        item_id = object_id(item["_id"])
                        if item_id in owners:
                            raise ValueError("duplicate order-item ObjectId")
                        owners[item_id] = (ident, owner)
                        append("order_items", key("order_items", item_id), created, updated, ident, ref("products", item["product"]),
                               item["name"], item.get("image", ""), money(item["price"]), item["quantity"])
                    for position, status in enumerate(d.get("status_history", [])):
                        stamp = date(status["date"])
                        append("order_statuses", key("order_statuses", f"{oid}/{position}"), stamp, stamp,
                               ident, status["status"], status.get("note", ""))
                elif collection == "carts":
                    account = ref("users", d["user"])
                    for item in d.get("items", []):
                        product = ref("products", item["product"])
                        append("cart_items", key("cart_items", f"{account}/{product}"), created, updated, account, product, item["quantity"])
                elif collection == "reviews":
                    append("reviews", *parent, ref("products", d["product"]), ref("users", d["user"]),
                           d["rating"], d.get("comment", ""))
                else:
                    item = object_id(d["orderItemId"])
                    if owners.get(item) != (ref("orders", d["order"]), ref("users", d["user"])):
                        raise ValueError("return ownership or order-item mismatch")
                    append("return_requests", *parent, key("order_items", item), d["reason"], d.get("comment", ""), d.get("status", "pending"))
            except (KeyError, TypeError, ValueError, ArithmeticError):
                errors.append(f"{collection} row {index}: invalid or missing field, duplicate child ID, or unresolved reference")

    for table, records in rows.items():
        keys = UNIQUE.get(table, ()) + (((0, 1),) if table == "product_images" else ((0,),))
        for columns in keys:
            seen = set()
            for index, record in enumerate(records, 1):
                values = tuple(record[i] for i in columns)
                if values in seen:
                    errors.append(f"{table} row {index}: duplicate key in columns {','.join(COLUMNS[table].split()[i] for i in columns)}")
                seen.add(values)
    if errors:
        raise ValueError("\n".join(errors))
    return rows


def apply(dsn, rows, commit=False):
    import psycopg
    with psycopg.connect(dsn) as connection:
        with connection.cursor() as cursor:
            cursor.execute("select pg_advisory_xact_lock(526723178701)")
            for table, records in rows.items():
                columns = COLUMNS[table].split()
                query = f"insert into {table} ({','.join(columns)}) values ({','.join(['%s'] * len(columns))})"
                for index, record in enumerate(records, 1):
                    try:
                        cursor.execute(query, record)
                    except psycopg.Error as error:
                        raise ValueError(f"{table} row {index}: PostgreSQL rejected row (SQLSTATE {error.sqlstate})") from None
            cursor.execute("""
                update products p set rating = r.rating, num_reviews = r.review_count
                from (select product_id, round(avg(rating), 2) rating, count(*) review_count
                      from reviews group by product_id) r where p.id = r.product_id
                """)
        if not commit:
            connection.rollback()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("export_directory", type=Path)
    parser.add_argument("--commit", action="store_true", help="persist inserts instead of rollback")
    args = parser.parse_args()
    try:
        rows = transform(load_exports(args.export_directory))
        dsn = os.environ.get("CARTIFY_MIGRATION_DSN")
        if args.commit and not dsn:
            raise ValueError("CARTIFY_MIGRATION_DSN is required for --commit")
        if dsn:
            apply(dsn, rows, args.commit)
        print("Committed" if args.commit else "Dry run (database rolled back)" if dsn else "Offline validation only")
        for table, records in rows.items():
            print(f"{table}: {len(records)}")
    except (OSError, ValueError) as error:
        print(f"Migration failed: {error}", file=sys.stderr)
        return 1
    except Exception as error:
        print(f"Migration failed: {type(error).__name__}. Check target connectivity and permissions.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
