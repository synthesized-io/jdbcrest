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

import io.synthesized.e2e.comparison.JdbcrestBackends.BackendType;
import org.atpfivt.elara.api.ComparisonSource;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.util.List;

/** The JDBCRest backends without PostgREST, for library calls that have no HTTP counterpart. */
public final class DatabaseBackends implements ComparisonSource<BackendType> {
    private final JdbcrestBackends backends = new JdbcrestBackends();

    @Override
    public Class<BackendType> variantType() {
        return BackendType.class;
    }

    @Override
    public List<BackendType> variants() {
        return backends.variants().stream()
                .filter(backend -> backend != BackendType.POSTGREST)
                .toList();
    }

    @Override
    public List<ParameterResolver> parameterResolvers(BackendType variant) {
        return backends.parameterResolvers(variant);
    }
}
