package com.alive.backend;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The integration suites truncate tables. Never inherit the application's deployment data source. */
public abstract class DatabaseTest {

    @DynamicPropertySource
    static void isolatedDatabase(DynamicPropertyRegistry properties) {
        String port = System.getenv("ALIVE_TEST_MYSQL_PORT");
        if (port == null || port.isBlank()) {
            properties.add("spring.datasource.url", () ->
                    "jdbc:h2:mem:alive_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE");
            properties.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
            properties.add("spring.datasource.username", () -> "sa");
            properties.add("spring.datasource.password", () -> "");
        } else {
            int localPort = Integer.parseInt(port);
            properties.add("spring.datasource.url", () -> "jdbc:mysql://127.0.0.1:" + localPort
                    + "/alive_test?serverTimezone=Asia/Shanghai&sslMode=REQUIRED");
            properties.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
            properties.add("spring.datasource.username", () -> "alive_test");
            properties.add("spring.datasource.password", () -> System.getenv("ALIVE_TEST_MYSQL_PASSWORD"));
        }
    }
}
