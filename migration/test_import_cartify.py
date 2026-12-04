import copy
import os
import unittest
from import_cartify import transform, apply, COLLECTIONS

STAMP = "2024-03-04T12:00:00Z"


def oid(number):
    return {"$oid": f"{number:024x}"}


def doc(number, **fields):
    return dict(_id=oid(number), createdAt={"$date": STAMP}, updatedAt=STAMP, **fields)


def fixture():
    data = {name: [] for name in COLLECTIONS}
    data["users"] = [doc(1, name="Fixture", email="FIXTURE@example.test", password="$2b$10$" + "a" * 53)]
    data["categories"] = [doc(2, name="Fixture", slug="fixture")]
    data["products"] = [doc(3, name="Item", category=oid(2), price=10, stock=4, images=["https://example.test/image.png"])]
    data["coupons"] = [doc(4, code="TEST", discountValue=10)]
    address = dict(fullName="Fixture", phone="1234", line1="Sample", city="Sample",
                   state="Sample", postalCode="123", country="India")
    data["orders"] = [doc(5, user=oid(1), shippingAddress=address, itemsPrice=10, totalPrice=10,
                          status="delivered", status_history=[dict(status="delivered", date=STAMP)],
                          order_items=[dict(_id=oid(6), product=oid(3), name="Item", price=10, quantity=1)])]
    data["carts"] = [doc(7, user=oid(1), items=[dict(product=oid(3), quantity=2)])]
    data["reviews"] = [doc(8, user=oid(1), product=oid(3), rating=5)]
    data["returns"] = [doc(9, user=oid(1), order=oid(5), orderItemId=oid(6), reason="Fixture")]
    return data


class MigrationTest(unittest.TestCase):
    def test_relationships_money_and_hash_preserved(self):
        source = fixture()
        rows = transform(source)
        self.assertEqual(rows["products"][0][7], rows["categories"][0][0])
        self.assertEqual(rows["purchases"][0][3], rows["accounts"][0][0])
        self.assertEqual(rows["return_requests"][0][3], rows["order_items"][0][0])
        self.assertEqual(rows["accounts"][0][4], "fixture@example.test")
        self.assertEqual(rows["accounts"][0][5], source["users"][0]["password"])
        self.assertEqual(transform(copy.deepcopy(source)), rows)

    def test_duplicate_or_missing_ref_is_rejected(self):
        source = fixture()
        source["users"].append(doc(17, name="Other", email="FIXTURE@example.test", password="$2b$10$" + "a" * 53))
        with self.assertRaisesRegex(ValueError, "duplicate"):
            transform(source)
        source = fixture()
        source["returns"][0]["orderItemId"] = oid(999)
        with self.assertRaisesRegex(ValueError, "returns row"):
            transform(source)

    def test_database_dry_run_really_rolls_back(self):
        dsn = os.environ.get("CARTIFY_MIGRATION_DSN")
        if not dsn:
            self.skipTest("set CARTIFY_MIGRATION_DSN for a disposable database with Flyway initialized")
        import psycopg
        rows = transform(fixture())
        apply(dsn, rows, False)
        with psycopg.connect(dsn) as connection:
            self.assertEqual(connection.execute("select count(*) from accounts where id = %s",
                                                (rows["accounts"][0][0],)).fetchone()[0], 0)
