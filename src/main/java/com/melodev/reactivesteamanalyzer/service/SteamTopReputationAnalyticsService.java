package com.melodev.reactivesteamanalyzer.service;

import com.melodev.reactivesteamanalyzer.domain.GameRankedDto;
import com.melodev.reactivesteamanalyzer.domain.GameRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(2)
@Slf4j
public class SteamTopReputationAnalyticsService implements CommandLineRunner {

    private final ReputationCalculator reputationCalculator;
    private final GameRepository gameRepository;


    public SteamTopReputationAnalyticsService(
            ReputationCalculator reputationCalculator,
            GameRepository gameRepository
    ) {
        this.reputationCalculator = reputationCalculator;
        this.gameRepository = gameRepository;
    }


    @Override
    public void run(String... args) throws Exception {
        log.info("Pipeline Start");

        gameRepository.findAll()
                .log("Pipeline")
                .take(10)
                .map(game -> new GameRankedDto(
                        game.appId(), game, reputationCalculator.apply(game)
                ))
                .doOnTerminate(() -> log.debug("Pipeline End"))
                .subscribe(g -> log.debug("GameDto: {}", g.toString()));

        System.exit(0);
    }
}
