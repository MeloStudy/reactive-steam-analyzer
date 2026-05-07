package com.melodev.reactivesteamanalyzer.infrastructure;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.melodev.reactivesteamanalyzer.domain.Game;

import java.sql.Date;
import java.util.Arrays;
import java.util.List;

public record GameCsv(
        @JsonProperty("appid") String id,
        String name,
        @JsonProperty("release_date") String releaseDate,
        String publisher,
        String genres,
        @JsonProperty("positive_ratings") String positiveRatings,
        @JsonProperty("negative_ratings") String negativeRatings,
        String price
) {
    public Game toDomain() {
        return new Game(
                Long.valueOf(id),
                name,
                Date.valueOf(releaseDate),
                genresList(),
                Long.valueOf(positiveRatings),
                Long.valueOf(negativeRatings),
                Double.valueOf(price)
        );
    }

    public List<String> genresList() {
        return genres != null ? Arrays.asList(genres.split(";")) : List.of();
    }
}
