-- Runs as the instance owner, in its default schema DB2INST1. Table and column names are quoted to keep
-- them lower case, as on PostgreSQL.
CREATE TABLE "users" (
    "id"   INTEGER NOT NULL PRIMARY KEY,
    "name" VARCHAR(200) NOT NULL
);

CREATE TABLE "empty_table" (
    "id"   INTEGER NOT NULL PRIMARY KEY,
    "note" VARCHAR(1000)
);

CREATE TABLE "products" (
    "id"    INTEGER NOT NULL PRIMARY KEY,
    "title" VARCHAR(200) NOT NULL,
    "price" DECIMAL(10,2) NOT NULL DEFAULT 0
);

-- Seed data
INSERT INTO "users"("id", "name") VALUES (1, 'Alice');
INSERT INTO "users"("id", "name") VALUES (2, 'Bob');

INSERT INTO "products"("id", "title", "price") VALUES (100, 'Apples', 1.99);
INSERT INTO "products"("id", "title", "price") VALUES (101, 'Bananas', 0.99);
INSERT INTO "products"("id", "title", "price") VALUES (102, 'Carrots', 2.49);

-- One column per type whose JSON rendering is easy to get wrong, for FieldSerializationComparisonTest;
-- the same table as in init.sql. Db2 has no json, inet, time zone aware, interval or uuid types, its
-- TIME has no fractional seconds and table columns cannot be arrays, so those columns are left out and
-- the corresponding tests are skipped.
CREATE TABLE "type_samples" (
    "id"          INTEGER NOT NULL PRIMARY KEY,
    "c_date"      DATE,
    "c_timestamp" TIMESTAMP(6),
    "c_bytea"     VARBINARY(16),
    "c_numeric"   DECIMAL(10,2),
    "c_bigint"    BIGINT,
    "c_xml"       XML,
    "c_bool"      BOOLEAN,
    "c_float8"    DOUBLE
);

INSERT INTO "type_samples" VALUES (
    1,
    '2024-01-07',
    '2024-01-07-04.30.57.319412',
    BX'DEADBEEF',
    1.50,
    9007199254740993,
    '<a>1</a>',
    TRUE,
    1.5
);

INSERT INTO "type_samples" ("id") VALUES (2);

-- For HasRowsComparisonTest: a table with a quoted name, a view whose column fails on every row
-- and a view whose filter fails on every row.
CREATE TABLE "Mixed Case" ("id" INTEGER NOT NULL PRIMARY KEY);
INSERT INTO "Mixed Case"("id") VALUES (1);
CREATE VIEW "failing_column" AS SELECT 1 / ("id" - "id") AS "ratio" FROM "users";
CREATE VIEW "failing_filter" AS SELECT "id" FROM "users" WHERE 1 / ("id" - "id") = 1;
