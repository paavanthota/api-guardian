package com.apiguardian;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ApiGuardianApplicationTests {

    @Test
    void contextLoads() {
        // Verifies Spring ApplicationContext loads cleanly with JPA, entities and endpoints
    }
}
