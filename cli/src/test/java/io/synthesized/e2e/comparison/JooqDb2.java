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
import org.testcontainers.containers.Db2Container;
import org.testcontainers.ext.ScriptUtils;
import org.testcontainers.jdbc.JdbcDatabaseDelegate;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class JooqDb2 implements Backend {
    private static final DockerImageName IMAGE = DockerImageName.parse("icr.io/db2_community/db2:12.1.5.0")
            .asCompatibleSubstituteFor("ibmcom/db2");

    @Override
    public Endpoint start(Store store) {
        var db2 = Backend.keep(store, new Db2Container(IMAGE)
                .acceptLicense()
                .withStartupTimeout(Duration.ofMinutes(15))
                .withNetwork(Backend.network(store)).withNetworkAliases("db2"));
        db2.start();
        ScriptUtils.runInitScript(new JdbcDatabaseDelegate(db2, ""), "db/initdb2.sql");

        Map<String, Object> properties = new HashMap<>();
        properties.put("spring.datasource.url", db2.getJdbcUrl());
        properties.put("spring.datasource.username", db2.getUsername());
        properties.put("spring.datasource.password", db2.getPassword());
        properties.put("spring.datasource.driver-class-name", db2.getDriverClassName());
        properties.put("jdbcrest.database-type", "JOOQ_DB2");
        // Db2 folds the unquoted user name into the upper case name of its default schema.
        return Backend.startApplication(store, properties, db2.getUsername().toUpperCase(Locale.ROOT));
    }
}
