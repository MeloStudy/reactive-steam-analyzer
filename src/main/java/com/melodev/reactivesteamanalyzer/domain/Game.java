package com.melodev.reactivesteamanalyzer.domain;

import java.util.Date;
import java.util.List;

public record Game(
        Long appId,
        String name,
        Date releaseDate,
        List<String> genres,
        Long positiveRatings,
        Long negativeRatings,
        Double price
) {
}
