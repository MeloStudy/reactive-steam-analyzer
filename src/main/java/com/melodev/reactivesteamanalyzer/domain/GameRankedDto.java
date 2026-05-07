package com.melodev.reactivesteamanalyzer.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@AllArgsConstructor
@Getter
@Setter
@ToString
public class GameRankedDto {
    private Long id;
    private Game game;
    private Long reputation;
}
