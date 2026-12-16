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
package io.synthesized.jdbcrest;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

public sealed interface QueryTranspiler permits
        PostgreQueryTranspiler, JooqQueryTranspiler {

    /**
     * One query that returns, one per row, the zero-based position in {@code tables} of each table that has a
     * row: a {@code UNION ALL} of one branch per table. It checks each table with {@code EXISTS (SELECT 1 ...)},
     * which selects no column of the tables. Whether the columns of a view are still evaluated depends on the
     * database: PostgreSQL, SAP HANA, Db2 and SQL Server skip them, but H2 evaluates them, so on H2 a view whose
     * column fails on a row makes the query fail.
     *
     * @param tables at least one table
     */
    String toHasRowsSQL(List<TableName> tables);

    default String toSQL(TableName table, @Nullable Integer limit, @Nullable Integer offset,
                 QueryAst.@Nullable Expr query) {
        return toSQL(table, limit, offset, query, null);
    }

    String toSQL(TableName table, @Nullable Integer limit, @Nullable Integer offset,
                 QueryAst.@Nullable Expr query, @Nullable Map<String, ? extends @Nullable String> columns);

}
