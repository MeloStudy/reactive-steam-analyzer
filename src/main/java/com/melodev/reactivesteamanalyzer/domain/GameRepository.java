package com.melodev.reactivesteamanalyzer.domain;

import reactor.core.publisher.Flux;

public interface GameRepository {
    Flux<Game> findAll();
}
