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

import io.synthesized.e2e.comparison.BackendsComparisonTest;
import io.synthesized.e2e.comparison.Skip;
import io.synthesized.jdbcrest.DataRetrieval;
import io.synthesized.jdbcrest.JooqQueryTranspiler;
import io.synthesized.jdbcrest.TableName;
import org.jooq.tools.jdbc.JDBCUtils;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static io.synthesized.e2e.comparison.JdbcrestBackends.BackendType.H2;
import static io.synthesized.e2e.comparison.JdbcrestBackends.BackendType.MSSQL;
import static io.synthesized.e2e.comparison.JdbcrestBackends.BackendType.POSTGREST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@BackendsComparisonTest
@Skip(value = POSTGREST, description = "hasRows is a library API with no HTTP endpoint")
public class HasRowsComparisonTest {

    @Test
    void emptyTableHasNoRows(DataSource dataSource) throws SQLException {
        assertThat(hasRows(dataSource, "empty_table")).isFalse();
    }

    @Test
    void tableWithRowsHasRows(DataSource dataSource) throws SQLException {
        assertThat(hasRows(dataSource, "users")).isTrue();
    }

    @Test
    void missingTableIsThrown(DataSource dataSource) throws SQLException {
        DataRetrieval retrieval = retrieval(dataSource);
        TableName table = table(dataSource, "missing_table");
        assertThatThrownBy(() -> retrieval.hasRows(table)).isInstanceOf(SQLException.class);
    }

    @Test
    void quotedNameIsReadAsWritten(DataSource dataSource) throws SQLException {
        assertThat(hasRows(dataSource, "Mixed Case")).isTrue();
    }

    @Test
    @Skip(value = MSSQL, description = "The default collation of SQL Server ignores the case of names")
    void nameInAnotherCaseIsThrown(DataSource dataSource) throws SQLException {
        DataRetrieval retrieval = retrieval(dataSource);
        TableName table = table(dataSource, "mixed case");
        assertThatThrownBy(() -> retrieval.hasRows(table)).isInstanceOf(SQLException.class);
    }

    @Test
    @Skip(value = H2, description = "H2 evaluates the columns of a view even under EXISTS")
    void columnsAreNotEvaluated(DataSource dataSource) throws SQLException {
        assertThat(hasRows(dataSource, "failing_column")).isTrue();
    }

    @Test
    void failureOfAnExistingTableIsThrown(DataSource dataSource) throws SQLException {
        DataRetrieval retrieval = retrieval(dataSource);
        TableName table = table(dataSource, "failing_filter");
        assertThatThrownBy(() -> retrieval.hasRows(table)).isInstanceOf(SQLException.class);
    }

    @Test
    void manyTablesAreReportedInRequestOrder(DataSource dataSource) throws SQLException {
        String schema = schema(dataSource);
        var users = new TableName(schema, "users");
        var empty = new TableName(schema, "empty_table");
        var quoted = new TableName(schema, "Mixed Case");

        var rows = retrieval(dataSource).hasRows(List.of(users, empty, quoted, users));

        assertThat(rows).containsExactly(
                Map.of("schema", schema, "table", "users", "hasRows", true),
                Map.of("schema", schema, "table", "empty_table", "hasRows", false),
                Map.of("schema", schema, "table", "Mixed Case", "hasRows", true),
                Map.of("schema", schema, "table", "users", "hasRows", true));
        assertThat(rows.get(0).keySet()).containsExactly("schema", "table", "hasRows");
    }

    @Test
    void noTablesNeedNoQuery(DataSource dataSource) throws SQLException {
        assertThat(retrieval(dataSource).hasRows(List.of())).isEmpty();
    }

    @Test
    void missingTableFailsTheBatch(DataSource dataSource) throws SQLException {
        DataRetrieval retrieval = retrieval(dataSource);
        String schema = schema(dataSource);
        var tables = List.of(new TableName(schema, "users"), new TableName(schema, "missing_table"));
        assertThatThrownBy(() -> retrieval.hasRows(tables)).isInstanceOf(SQLException.class);
    }

    private static boolean hasRows(DataSource dataSource, String table) throws SQLException {
        return retrieval(dataSource).hasRows(table(dataSource, table));
    }

    private static TableName table(DataSource dataSource, String name) throws SQLException {
        return new TableName(schema(dataSource), name);
    }

    private static DataRetrieval retrieval(DataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            return new DataRetrieval(dataSource, new JooqQueryTranspiler(JDBCUtils.dialect(connection)));
        }
    }

    private static String schema(DataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            return connection.getSchema();
        }
    }
}
