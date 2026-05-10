package com.melodev.reactivesteamanalyzer.service;

import com.melodev.reactivesteamanalyzer.domain.GameRepository;
import com.melodev.reactivesteamanalyzer.domain.dto.GameRankedDto;
import com.melodev.reactivesteamanalyzer.domain.exception.DatasetEmpty;
import com.melodev.reactivesteamanalyzer.infrastructure.SupportInfoCsv;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

@Service
@Order(2)
@Slf4j
public class SteamTopReputationAnalyticsService implements CommandLineRunner {

    private final ReputationCalculator reputationCalculator;
    private final GameRepository gameRepository;
    private static final Marker PIPE = MarkerFactory.getMarker("Pipeline");

    public SteamTopReputationAnalyticsService(
            ReputationCalculator reputationCalculator,
            GameRepository gameRepository) {
        this.reputationCalculator = reputationCalculator;
        this.gameRepository = gameRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        long startTime = System.currentTimeMillis();
        log.info(PIPE, "============Pipeline Start============");
        // read from file, calculate reputation and map to DTO
        Flux<GameRankedDto> pipeline = gameRepository.findAll()
                .switchIfEmpty(Mono.error(new DatasetEmpty("No games were found")))
                .map(game ->
                        new GameRankedDto(game.appId(), game, reputationCalculator.apply(game))
                );

        // get top 5 by reputation
        pipeline = getTopKByReputation(pipeline, 5)
                .doOnSubscribe(s -> log.info(PIPE, "Searching for the top 5 games in the dataset..."))
                .doOnNext(g -> log.info(PIPE, "Top Game Found: {} | Reputation: {}",
                        g.getGame().name(), g.getReputation()));

        // add Website
        pipeline = aggregateWebsite(pipeline);

        //
        printResults(pipeline)
                .onErrorResume(e -> {
                    log.error(PIPE, "❌ Pipeline failed: {}", e.getMessage());
                    return Mono.empty();
                })
                .doOnTerminate(() -> {
                    long endTime = System.currentTimeMillis();
                    log.info(PIPE, "Pipeline finalized: {} ms", (endTime - startTime));
                })
                .block(); // subscribe and block until the subscription is complete
    }

    private Flux<GameRankedDto> getTopKByReputation(Flux<GameRankedDto> rankedGames, int k) {
        // Alternative
        // memory intensive for large datasets
        // .sort((g1, g2) -> g2.getReputation().compareTo(g1.getReputation())).take(k)

        Comparator<GameRankedDto> byReputation = Comparator.comparing(GameRankedDto::getReputation);
        return rankedGames
                .reduce(new PriorityQueue<>(k + 1, byReputation), (pq, game) -> {
                    pq.add(game);
                    if (pq.size() > k) pq.poll(); // keep heap with size 5
                    return pq;
                })
                // Flux from Iterable - Sync
                .flatMapIterable(pq -> pq.stream()
                        .sorted(byReputation.reversed()) // order desc
                        .toList());
    }

    private Flux<GameRankedDto> aggregateWebsite(Flux<GameRankedDto> topGames) {
        return topGames.collectList()
                // from Mono to Flux
                .flatMapMany(games -> {
                    var ids = games.stream().map(GameRankedDto::getId).toList();
                    log.info(PIPE, "Aggregating website info for {} top games", games.size());

                    return gameRepository.findSupportInfoBySteamAppIdList(ids)
                            .collectMap(SupportInfoCsv::id, SupportInfoCsv::website)
                            .flatMapMany(webMap -> Flux.fromIterable(games)
                                    .map(w -> {
                                        String website = webMap.getOrDefault(w.getId().toString(), "Not found in dataset");
                                        GameRankedDto updatedDto = w.withWebsite(website);
                                        log.info(PIPE, "Aggregated: {} -> {}", updatedDto.getGame().name(), website);
                                        return updatedDto;
                                    })
                            );
                });
    }

    private Mono<List<GameRankedDto>> printResults(Flux<GameRankedDto> pipeline) {
        return pipeline
                .collectList()
                .doOnNext(winners -> {
                    log.info(PIPE, "============Summary============");
                    for (int i = 0; i < winners.size(); i++) {
                        GameRankedDto game = winners.get(i);
                        String name = game.getGame().name();
                        long reputation = game.getReputation();
                        String website = game.getWebsite();
                        log.info(
                                PIPE, "Rank #{} | {} (Reputation: {}) | Website: {}",
                                (i + 1), name, reputation, website
                        );
                    }
                });
    }

}
