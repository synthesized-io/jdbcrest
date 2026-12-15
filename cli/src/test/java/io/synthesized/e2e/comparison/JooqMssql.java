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
package io.synthesized.e2e.comparison;

import org.junit.jupiter.api.extension.ExtensionContext.Store;
import org.testcontainers.containers.MSSQLServerContainer;
import org.testcontainers.ext.ScriptUtils;
import org.testcontainers.jdbc.JdbcDatabaseDelegate;

import java.util.HashMap;
import java.util.Map;

public class JooqMssql implements Backend {
    @Override
    public Endpoint start(Store store) {
        var mssql = Backend.keep(store, new MSSQLServerContainer<>("mcr.microsoft.com/mssql/server:2022-latest")
                .acceptLicense()
                .withNetwork(Backend.network(store)).withNetworkAliases("mssql"));
        mssql.start();
        ScriptUtils.runInitScript(new JdbcDatabaseDelegate(mssql, ""), "db/initmssql.sql");

        Map<String, Object> properties = new HashMap<>();
        properties.put("spring.datasource.url", mssql.getJdbcUrl());
        properties.put("spring.datasource.username", mssql.getUsername());
        properties.put("spring.datasource.password", mssql.getPassword());
        properties.put("spring.datasource.driver-class-name", mssql.getDriverClassName());
        properties.put("jdbcrest.database-type", "JOOQ_MSSQL");
        return Backend.startApplication(store, properties, "dbo");
    }
}
