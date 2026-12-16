-- Runs as sa in the master database, in its default schema dbo.
CREATE TABLE dbo.users (
    id   INTEGER PRIMARY KEY,
    name NVARCHAR(200) NOT NULL
);

CREATE TABLE dbo.empty_table (
    id   INTEGER PRIMARY KEY,
    note NVARCHAR(MAX)
);

CREATE TABLE dbo.products (
    id    INTEGER PRIMARY KEY,
    title NVARCHAR(200) NOT NULL,
    price DECIMAL(10,2) NOT NULL DEFAULT 0
);

-- Seed data
INSERT INTO dbo.users(id, name) VALUES (1, 'Alice');
INSERT INTO dbo.users(id, name) VALUES (2, 'Bob');

INSERT INTO dbo.products(id, title, price) VALUES (100, 'Apples', 1.99);
INSERT INTO dbo.products(id, title, price) VALUES (101, 'Bananas', 0.99);
INSERT INTO dbo.products(id, title, price) VALUES (102, 'Carrots', 2.49);

-- One column per type whose JSON rendering is easy to get wrong, for FieldSerializationComparisonTest;
-- the same table as in init.sql. SQL Server 2022 has no json, inet, interval, time zone aware time or
-- boolean types and no array columns, so those columns are left out and the corresponding tests are
-- skipped.
CREATE TABLE dbo.type_samples (
    id            INTEGER PRIMARY KEY,
    c_date        DATE,
    c_timestamp   DATETIME2(6),
    c_timestamptz DATETIMEOFFSET(6),
    c_time        TIME(6),
    c_bytea       VARBINARY(16),
    c_numeric     DECIMAL(10,2),
    c_bigint      BIGINT,
    c_xml         XML,
    c_uuid        UNIQUEIDENTIFIER,
    c_bool        BIT,
    c_float8      FLOAT
);

INSERT INTO dbo.type_samples VALUES (
    1,
    '2024-01-07',
    '2024-01-07T04:30:57.319412',
    '2024-01-07T04:30:57.319412+02:00',
    '04:30:57.5',
    0xDEADBEEF,
    1.50,
    9007199254740993,
    '<a>1</a>',
    'a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11',
    1,
    1.5
);

INSERT INTO dbo.type_samples (id) VALUES (2);

-- For HasRowsComparisonTest: a table with a quoted name, a view whose column fails on every row
-- and a view whose filter fails on every row.
CREATE TABLE dbo."Mixed Case" (id INTEGER PRIMARY KEY);
INSERT INTO dbo."Mixed Case"(id) VALUES (1);
CREATE VIEW dbo.failing_column AS SELECT 1 / (id - id) AS ratio FROM dbo.users;
CREATE VIEW dbo.failing_filter AS SELECT id FROM dbo.users WHERE 1 / (id - id) = 1;
