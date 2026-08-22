package com.sajhastock;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifies the full Spring application context wires up (all beans, security, JPA) using an
 * in-memory H2 database and with the demo seeder disabled.
 */
@SpringBootTest
@ActiveProfiles("test")
class SajhaStockApplicationTests {

    @Test
    void contextLoads() {
    }
}
