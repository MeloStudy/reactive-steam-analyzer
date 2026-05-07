package com.melodev.reactivesteamanalyzer.service;

import com.melodev.reactivesteamanalyzer.domain.Game;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReputationCalculatorTest {
    private ReputationCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new ReputationCalculator();
    }

    @ParameterizedTest(name = "Positives: {0}, Negatives: {1} -> Expect reputation: {2}")
    @CsvSource({
            "0, 0, 0",       // Base Case: 0 reviews
            "100, 0, 500",   // 100% positives: 5 * (100-0)
            "90, 10, 320",   // 90% positives: 4 * (90-10)
            "70, 30, 120",   // 70% positives:  3 * (70-30)
            "50, 50, 0",     // 50% positives: 2 * (50-50)
            "49, 51, -2"     // <50% positives: 1 * (49-51) - Negative reputation
    })
    void shouldCalculateCorrectReputation(long positives, long negatives, long expectedReputation) {
        // Arrange
        Game game = new Game(0L, "Game", new Date(), List.of(), positives, negatives, 0.0);

        // Act
        Long result = calculator.apply(game);

        // Assert
        assertEquals(expectedReputation, result);
    }

    @Test
    void shouldHandleHighVolumeOfReviews() {
        // Arrange
        long positives = 9100200L;
        long negatives = 5100200L;
        Game game = new Game(0L, "Game", new Date(), List.of(), positives, negatives, 0.0);

        // Act
        Long result = calculator.apply(game);

        // Assert: 2 * (9100200 - 5100200L) = 8000000L
        assertEquals(8000000L, result);
    }
}