/*
 * Copyright 2026 Synthesized Ltd
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.synthesized.e2e;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.synthesized.e2e.comparison.BackendsComparisonTest;
import io.synthesized.e2e.comparison.Skip;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.synthesized.e2e.comparison.JdbcrestBackends.BackendType.DB2;
import static io.synthesized.e2e.comparison.JdbcrestBackends.BackendType.H2;
import static io.synthesized.e2e.comparison.JdbcrestBackends.BackendType.MSSQL;
import static io.synthesized.e2e.comparison.JdbcrestBackends.BackendType.SAP_HANA;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesRegex;
import static org.hamcrest.Matchers.nullValue;

/**
 * How each column type of the {@code type_samples} table is rendered in the JSON body, run against
 * PostgREST and against JDBCRest on Postgres, H2 and (with the pro jOOQ edition) SAP HANA.
 *
 * <p>Reading a row through plain JDBC and handing it to a JSON serialiser silently changes values:
 * dates become epoch numbers, driver wrappers become nested objects, fractions and offsets are lost,
 * arrays and XML fail to serialise. PostgREST is the reference: it returns every value in the text
 * form Postgres itself prints (ISO 8601 for dates and times, exact numerics, nested JSON for
 * json/jsonb, JSON arrays for arrays), so the expectations below describe that form. The table holds
 * one column per type that is prone to such changes, one row with a value that exercises precision,
 * offset or scale, and one row of NULLs. Each test selects only the column under test so that a
 * column one backend cannot serialise at all does not mask the result for the other types.
 *
 * <p>Not every backend has every type. A column a database cannot store with the same value is left
 * out of its {@code type_samples} table (see {@code db/inith2.sql} and {@code db/inithana.sql}) and
 * the corresponding test declares which backends to skip with {@link Skip}.
 */
@BackendsComparisonTest
public class FieldSerializationComparisonTest {

    private static final String TABLE = "type_samples";

    /** Fetches column {@code column} of row 1 and returns the validatable response. */
    private static ValidatableResponse column(RequestSpecification request, String column) {
        return request
                .when()
                .get(TABLE + "?select=" + column + "&id=eq.1")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("size()", equalTo(1));
    }

    /** Raw JSON text of column {@code column} of row 1, for assertions that depend on the number syntax. */
    private static String rawColumn(RequestSpecification request, String column) {
        return column(request, column).extract().asString();
    }

    // --- Row level -----------------------------------------------------------------------------

    @Test
    void wholeRowIsReturned(RequestSpecification request) {
        request
                .when()
                .get(TABLE + "?id=eq.1")
                .then()
                .log().body()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].id", equalTo(1));
    }

    @Test
    void columnsKeepTableOrder(RequestSpecification request) {
        String body = request.when().get(TABLE + "?select=id,c_date,c_numeric,c_bigint,c_bool&id=eq.1")
                .then().log().ifValidationFails().statusCode(200).extract().asString();
        List<String> expectedOrder = List.of("\"id\"", "\"c_date\"", "\"c_numeric\"", "\"c_bigint\"", "\"c_bool\"");
        int previous = -1;
        for (String key : expectedOrder) {
            int position = body.indexOf(key);
            assertThat("column " + key + " present in " + body, position, Matchers.greaterThanOrEqualTo(0));
            assertThat("column " + key + " keeps table order in " + body, position, Matchers.greaterThan(previous));
            previous = position;
        }
    }

    @Test
    void nullsAreJsonNull(RequestSpecification request) {
        request
                .when()
                .get(TABLE + "?select=c_date,c_timestamp,c_bytea,c_numeric&id=eq.2")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].c_date", nullValue())
                .body("[0].c_timestamp", nullValue())
                .body("[0].c_bytea", nullValue())
                .body("[0].c_numeric", nullValue());
    }

    // --- Types a driver returns as a wrapper object rather than a plain value -------------------

    @Test
    void date(RequestSpecification request) {
        column(request, "c_date").body("[0].c_date", equalTo("2024-01-07"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no JSON column type")
    @Skip(value = DB2, description = "Db2 has no JSON column type")
    @Skip(value = MSSQL, description = "SQL Server 2022 has no JSON column type")
    void json(RequestSpecification request) {
        column(request, "c_json").body("[0].c_json.tier", equalTo("gold"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no JSON column type")
    @Skip(value = H2, description = "H2 has a single JSON type, covered by json()")
    @Skip(value = DB2, description = "Db2 has no JSON column type")
    @Skip(value = MSSQL, description = "SQL Server 2022 has no JSON column type")
    void jsonb(RequestSpecification request) {
        column(request, "c_jsonb").body("[0].c_jsonb.tier", equalTo("gold"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no network address type")
    @Skip(value = H2, description = "H2 has no network address type")
    @Skip(value = DB2, description = "Db2 has no network address type")
    @Skip(value = MSSQL, description = "SQL Server has no network address type")
    void inet(RequestSpecification request) {
        column(request, "c_inet").body("[0].c_inet", equalTo("192.168.0.1/24"));
    }

    // --- Types where precision, offset or the textual form is easily lost ----------------------

    @Test
    void timestamp(RequestSpecification request) {
        column(request, "c_timestamp").body("[0].c_timestamp", equalTo("2024-01-07T04:30:57.319412"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no time zone aware timestamp")
    @Skip(value = DB2, description = "Db2 has no time zone aware timestamp")
    void timestamptz(RequestSpecification request) {
        // Stored as 04:30:57.319412+02; the session time zone of the database containers is UTC.
        column(request, "c_timestamptz")
                .body("[0].c_timestamptz", equalTo("2024-01-07T02:30:57.319412+00:00"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA TIME has no fractional seconds")
    @Skip(value = DB2, description = "Db2 TIME has no fractional seconds")
    void time(RequestSpecification request) {
        column(request, "c_time").body("[0].c_time", equalTo("04:30:57.5"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no time zone aware time")
    @Skip(value = DB2, description = "Db2 has no time zone aware time")
    @Skip(value = MSSQL, description = "SQL Server has no time zone aware time")
    void timetz(RequestSpecification request) {
        column(request, "c_timetz").body("[0].c_timetz", equalTo("04:30:57.5+02"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no interval type")
    @Skip(value = DB2, description = "Db2 has no interval type")
    @Skip(value = MSSQL, description = "SQL Server has no interval type")
    void interval(RequestSpecification request) {
        column(request, "c_interval").body("[0].c_interval", equalTo("1 day 02:03:04"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no interval type")
    @Skip(value = H2, description = "H2 folds interval hours into days")
    @Skip(value = DB2, description = "Db2 has no interval type")
    @Skip(value = MSSQL, description = "SQL Server has no interval type")
    void intervalKeepsHoursBeyondADay(RequestSpecification request) {
        // Postgres does not fold 25 hours into a day; a typed interval binding would.
        column(request, "c_interval_hours").body("[0].c_interval_hours", equalTo("25:00:00"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no interval type")
    @Skip(value = H2, description = "H2 keeps one sign for the whole interval")
    @Skip(value = DB2, description = "Db2 has no interval type")
    @Skip(value = MSSQL, description = "SQL Server has no interval type")
    void intervalKeepsTheSignOfEachPart(RequestSpecification request) {
        column(request, "c_interval_mixed").body("[0].c_interval_mixed", equalTo("1 day -02:00:00"));
    }

    @Test
    void bytea(RequestSpecification request) {
        column(request, "c_bytea").body("[0].c_bytea", equalTo("\\xdeadbeef"));
    }

    // --- Numbers that must stay exact, and types that may fail to serialise at all -------------

    @Test
    void numericKeepsScale(RequestSpecification request) {
        assertThat(rawColumn(request, "c_numeric"),
                matchesRegex("(?s).*\"c_numeric\"\\s*:\\s*1\\.50\\s*[,}].*"));
    }

    @Test
    void bigintAbove2Pow53IsExact(RequestSpecification request) {
        assertThat(rawColumn(request, "c_bigint"), containsString("9007199254740993"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "jOOQ cannot read array columns on SAP HANA")
    @Skip(value = DB2, description = "Db2 has no array columns")
    @Skip(value = MSSQL, description = "SQL Server has no array columns")
    void intArray(RequestSpecification request) {
        column(request, "c_int_array").body("[0].c_int_array", Matchers.contains(1, 2, 3));
    }

    @Test
    @Skip(value = SAP_HANA, description = "jOOQ cannot read array columns on SAP HANA")
    @Skip(value = DB2, description = "Db2 has no array columns")
    @Skip(value = MSSQL, description = "SQL Server has no array columns")
    void textArray(RequestSpecification request) {
        column(request, "c_text_array").body("[0].c_text_array", Matchers.contains("a", "b"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "jOOQ cannot read array columns on SAP HANA")
    @Skip(value = H2, description = "H2 returns TIME array elements without fractional seconds")
    @Skip(value = DB2, description = "Db2 has no array columns")
    @Skip(value = MSSQL, description = "SQL Server has no array columns")
    void timeArrayKeepsTheFraction(RequestSpecification request) {
        // The elements of a time array reach the driver as java.sql.Time, which has no fraction.
        column(request, "c_time_array")
                .body("[0].c_time_array", Matchers.contains("04:30:57.5", "04:30:58"));
    }

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no XML type")
    @Skip(value = H2, description = "H2 has no XML type")
    void xml(RequestSpecification request) {
        column(request, "c_xml").body("[0].c_xml", equalTo("<a>1</a>"));
    }

    // --- Control group: types that serialise correctly without any special handling ------------

    @Test
    @Skip(value = SAP_HANA, description = "SAP HANA has no UUID type")
    @Skip(value = DB2, description = "Db2 has no UUID type")
    void uuid(RequestSpecification request) {
        column(request, "c_uuid").body("[0].c_uuid", equalTo("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11"));
    }

    @Test
    void bool(RequestSpecification request) {
        column(request, "c_bool").body("[0].c_bool", equalTo(true));
    }

    @Test
    void float8(RequestSpecification request) {
        column(request, "c_float8").body("[0].c_float8", equalTo(1.5F));
    }

    // --- Column type metadata -------------------------------------------------------------------

    /**
     * PostgREST has no per-response type information. The one standard place that exposes column
     * types is the OpenAPI document served at the API root, whose {@code definitions.<table>}
     * entry lists every column with its Postgres type in {@code format}.
     */
    @Test
    void openApiRootDescribesColumnTypes(RequestSpecification request) {
        request
                .when()
                .get("/")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("definitions.type_samples.properties.c_date.format", equalTo("date"))
                .body("definitions.type_samples.properties.c_date.type", equalTo("string"))
                .body("definitions.type_samples.properties.c_timestamp.format",
                        equalTo("timestamp without time zone"))
                .body("definitions.type_samples.properties.c_numeric.format", equalTo("numeric"))
                .body("definitions.type_samples.properties.c_numeric.type", equalTo("number"))
                .body("definitions.type_samples.properties.c_bigint.format", equalTo("bigint"))
                .body("definitions.type_samples.properties.c_bigint.type", equalTo("integer"))
                .body("definitions.type_samples.properties.c_bytea.format", equalTo("bytea"));
    }

    /** Every relation the data endpoint can read is described, not only plain tables and views. */
    @Test
    @Skip(value = SAP_HANA, description = "The test relations are available only on PostgreSQL")
    @Skip(value = H2, description = "The test relations are available only on PostgreSQL")
    @Skip(value = DB2, description = "The test relations are available only on PostgreSQL")
    @Skip(value = MSSQL, description = "The test relations are available only on PostgreSQL")
    void openApiRootListsPartitionedTablesAndMaterializedViews(RequestSpecification request) {
        request
                .when()
                .get("/")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("paths", Matchers.hasKey("/events"))
                .body("definitions.events.properties.happened_on.format", equalTo("date"))
                .body("paths", Matchers.hasKey("/product_count"))
                .body("definitions.product_count.properties.n.format", equalTo("bigint"));
    }
}
