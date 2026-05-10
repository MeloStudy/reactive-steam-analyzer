package com.melodev.reactivesteamanalyzer.domain.dto;

import com.melodev.reactivesteamanalyzer.domain.Game;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@AllArgsConstructor
@Getter
@ToString
public class GameRankedDto {
    private final Long id;
    private final Game game;
    private final Long reputation;
    private final String website;

    public GameRankedDto(Long id, Game game, Long reputation) {
        this.id = id;
        this.game = game;
        this.reputation = reputation;
        this.website = null;
    }

    public GameRankedDto withWebsite(String website) {
        return new GameRankedDto(this.id, this.game, this.reputation, website);
    }
}
