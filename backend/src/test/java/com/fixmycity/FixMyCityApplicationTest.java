package com.fixmycity;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class FixMyCityApplicationTest {

    @Test
    void applicationContextLoads() {
        // The test passes when the application context starts successfully.
    }
}
