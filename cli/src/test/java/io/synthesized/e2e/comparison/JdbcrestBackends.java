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

import io.restassured.specification.RequestSpecification;
import io.synthesized.e2e.comparison.Backend.Endpoint;
import org.atpfivt.elara.api.ComparisonContext;
import org.atpfivt.elara.api.ComparisonSource;
import org.atpfivt.elara.api.Variant;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.support.TypeBasedParameterResolver;

import javax.sql.DataSource;
import java.util.List;
import java.util.function.Supplier;

public final class JdbcrestBackends implements ComparisonSource<JdbcrestBackends.BackendType> {
    private static final Namespace NAMESPACE = Namespace.create(JdbcrestBackends.class);

    public enum BackendType implements Variant {
        JOOQ_POSTGRES("jooq_postgres", JooqPostgres::new, false),
        H2("jooq_h2", JooqH2::new, false),
        POSTGREST("postgrest", Postgrest::new, false),
        SAP_HANA("jooq_hana", JooqHana::new, true),
        DB2("jooq_db2", JooqDb2::new, true),
        MSSQL("jooq_mssql", JooqMssql::new, true);

        private final String testName;
        private final Supplier<? extends Backend> create;
        private final boolean pro;

        BackendType(String testName, Supplier<? extends Backend> create, boolean pro) {
            this.testName = testName;
            this.create = create;
            this.pro = pro;
        }

        private boolean isPro() {
            return pro;
        }

        @Override
        public String testName() {
            return testName;
        }
    }

    @Override
    public Class<BackendType> variantType() {
        return BackendType.class;
    }

    @Override
    public List<BackendType> variants() {
        var backends = ComparisonSource.super.variants();
        boolean proEnabled = "pro".equalsIgnoreCase(System.getProperty("jooq.edition", "oss"));
        return proEnabled ? backends : backends.stream()
                .filter(backend -> !backend.isPro())
                .toList();
    }

    @Override
    public List<ParameterResolver> parameterResolvers(BackendType variant) {
        return List.of(new TypeBasedParameterResolver<RequestSpecification>() {
            @Override
            public RequestSpecification resolveParameter(ParameterContext parameter, ExtensionContext context) {
                return endpoint(variant, context).request();
            }
        }, new TypeBasedParameterResolver<DataSource>() {
            @Override
            public DataSource resolveParameter(ParameterContext parameter, ExtensionContext context) {
                DataSource dataSource = endpoint(variant, context).dataSource();
                if (dataSource == null) {
                    throw new ParameterResolutionException(variant.name() + " has no JDBC data source");
                }
                return dataSource;
            }
        });
    }

    private static Endpoint endpoint(BackendType variant, ExtensionContext context) {
        var store = ComparisonContext.classContext(context).getStore(NAMESPACE);
        return store.computeIfAbsent(variant, key -> {
            try {
                return key.create.get().start(store);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to start " + key.name(), e);
            }
        }, Endpoint.class);
    }
}
