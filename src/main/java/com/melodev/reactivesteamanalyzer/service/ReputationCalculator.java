package com.melodev.reactivesteamanalyzer.service;

import com.melodev.reactivesteamanalyzer.domain.Game;
import org.springframework.stereotype.Service;

import java.util.function.Function;

@Service
public class ReputationCalculator implements Function<Game, Long> {

    @Override
    public Long apply(Game game) {
        long positives = game.positiveRatings();
        long negatives = game.negativeRatings();

        int scale = getPositiveScale(positives, negatives);
        return scale * (positives - negatives);
    }

    private int getPositiveScale(long positives, long negatives) {
        long total = positives + negatives;
        if (total == 0) return 0;

        double percentage = (positives / (double) total) * 100;
        return determineMultiplier(percentage);
    }

    private int determineMultiplier(double percentage) {
        if (percentage >= 95) return 5;
        if (percentage >= 90) return 4;
        if (percentage >= 70) return 3;
        if (percentage >= 50) return 2;
        return 1;
    }

}
