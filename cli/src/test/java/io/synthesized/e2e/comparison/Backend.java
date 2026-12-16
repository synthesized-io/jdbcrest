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

import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;
import io.synthesized.App;
import org.junit.jupiter.api.extension.ExtensionContext.Store;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.jspecify.annotations.Nullable;
import org.testcontainers.containers.Network;

import javax.sql.DataSource;
import java.util.Map;

public interface Backend {
    Endpoint start(Store store) throws Exception;

    record Endpoint(String baseUri, int port, @Nullable DataSource dataSource) {
        public RequestSpecification request() {
            return RestAssured.given().baseUri(baseUri).port(port);
        }
    }

    static Network network(Store store) {
        return store.computeIfAbsent(Network.class, key -> Network.newNetwork(), Network.class);
    }

    static <T extends AutoCloseable> T keep(Store store, T resource) {
        store.put(new Object(), resource);
        return resource;
    }

    static Endpoint startApplication(Store store, Map<String, Object> properties, String schema) {
        properties.put("server.port", 0);
        SpringApplication app = new SpringApplication(App.class);
        app.setDefaultProperties(properties);
        var context = keep(store, (ServletWebServerApplicationContext) app.run());
        return new Endpoint("http://localhost/api/data/" + schema, context.getWebServer().getPort(),
                context.getBean(DataSource.class));
    }
}
