package com.melodev.reactivesteamanalyzer.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@SpringBootTest
@ActiveProfiles("test")
class SteamTopReputationAnalyticsServiceTest {

    @Autowired
    private SteamTopReputationAnalyticsService runner;

    @Test
    void shouldUseTestProfileAndReturnOk() {
        // fix re-execution behavior caused by context loading with SpringBootTest
        // Evaluate unit test approach, conditional on property runners or empty tests
        assertDoesNotThrow(() -> runner.run());
    }
}