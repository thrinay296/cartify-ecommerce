# Offline MongoDB data migration

`migration/import_cartify.py` uses approved offline exports from the eight original Mongoose collections. It never opens a MongoDB connection. Every export must be present as JSON Lines or a JSON array, using MongoDB Extended JSON or ISO dates. Supply an empty array for an empty collection.

Obtain a consistent, authorized source snapshot, store a separate `mongodump --archive` backup, and export `users`, `categories`, `products`, `coupons`, `orders`, `carts`, `reviews` and `returns` to matching .json filenames. Store the backup and exports in an access-controlled location because they include customer details and BCrypt hashes. Validate on a disposable PostgreSQL instance initialized with Flyway. Keep the app stopped during import.

```powershell
python -m pip install -r migration/requirements.txt
python migration/import_cartify.py C:/private/cartify-export
# Set CARTIFY_MIGRATION_DSN from your local secret store.
python migration/import_cartify.py C:/private/cartify-export
# Execute only after a successful database dry run and backup.
python migration/import_cartify.py C:/private/cartify-export --commit
```

Without a DSN the importer validates IDs, relationships, dates, decimal precision, password hashes, and duplicate natural keys offline. With a DSN it additionally executes the inserts and database constraints, rolling the transaction back unless `--commit` is set. Reports identify the collection/table, ordinal and SQLSTATE where available. Importing the same snapshot twice raises a conflict without partial writes.

The importer uses deterministic namespace UUIDs and inserts parents before children. It stores customer accounts including compatible BCrypt hashes, catalog rows, stock logs, carts, coupons, order items and snapshots, shipping addresses, status history, reviews and returns. Review aggregates come from imported reviews. Account profile address lists have no destination. Legacy payment flags and transaction references are omitted because the Express implementation could mark online orders paid without a processor; new import rows use the pending default. Preserve the protected source archive for reconciliation.

Before committing, take `pg_dump -Fc` of the target; test restoring it into a separate database using `pg_restore --exit-on-error`. A failed import rolls back automatically. To undo a committed import before cutover, restore the pre-import backup into a fresh database, verify counts and switch the isolated preview to that database. Do not restore over a shared target or discard post-cutover transactions.

**Interview question.** Why use UUIDv5 and one transaction? Stable IDs preserve references and make repeats detectable. Transactions keep a rejected row from leaving accounts, stock or orders partially migrated.
