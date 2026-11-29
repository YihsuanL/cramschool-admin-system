package com.gtalent.project;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("compose-test")
class ComposeIntegrationTest {

    @Test
    void contextLoadsWithDockerComposeServices() {
    }
}
