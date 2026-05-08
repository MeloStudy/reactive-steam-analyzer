package com.melodev.reactivesteamanalyzer.service;

import com.melodev.reactivesteamanalyzer.domain.GameRepository;
import com.melodev.reactivesteamanalyzer.domain.dto.GameRankedDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.util.PriorityQueue;

@Service
@Order(2)
@Slf4j(topic = "Pipeline")
public class SteamTopReputationAnalyticsService implements CommandLineRunner {

    private final ReputationCalculator reputationCalculator;
    private final GameRepository gameRepository;

    public SteamTopReputationAnalyticsService(
            ReputationCalculator reputationCalculator,
            GameRepository gameRepository) {
        this.reputationCalculator = reputationCalculator;
        this.gameRepository = gameRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("============Pipeline Start============");
        var pipeline = gameRepository.findAll()
                .log("Pipeline_Dto_mapping")
                .map(game -> new GameRankedDto(
                        game.appId(), game, reputationCalculator.apply(game)));

        pipeline = getTopKByReputation(pipeline, 5)
                .doOnNext(g -> log.info("Top Game: {}", g))
                .onErrorResume(throwable -> {
                    log.error("Top Reputation Analysis Error: {}", throwable.getMessage(), throwable);
                    return Mono.empty();
                });

        pipeline.blockLast(); // to block until the subscription is complete
        log.info("============Pipeline End============");
    }

    private Flux<GameRankedDto> getTopKByReputation(Flux<GameRankedDto> gameRankedDtoFlux, int k) {
        // Alternative
        // memory intensive for large datasets
        // .sort((g1, g2) -> g2.getReputation().compareTo(g1.getReputation())).take(n)

        Comparator<GameRankedDto> byReputation = Comparator.comparing(GameRankedDto::getReputation);
        return gameRankedDtoFlux.log("topK")
                .reduce(new PriorityQueue<>(k + 1, byReputation), (pq, game) -> {
                    pq.add(game);
                    if (pq.size() > k) pq.poll(); // keep heap with size 5
                    return pq;
                })
                .flatMapIterable(pq -> pq.stream()
                        .sorted(byReputation.reversed()) // order desc
                        .toList());
    }
}
