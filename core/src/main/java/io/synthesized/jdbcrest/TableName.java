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

import java.util.Objects;

/**
 * A table or view, by the exact names it has in the database.
 *
 * <p>Both names are required and must not be empty: jOOQ drops an empty part of a qualified name, so
 * {@code ("users", "")} would otherwise read a table named {@code users} instead of failing.
 */
public record TableName(String schema, String name) {

    public TableName {
        Objects.requireNonNull(schema, "schema");
        Objects.requireNonNull(name, "name");
        if (schema.isEmpty()) {
            throw new IllegalArgumentException("Empty schema");
        }
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Empty table name");
        }
    }
}
