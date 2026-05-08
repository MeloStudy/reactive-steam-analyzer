package com.melodev.reactivesteamanalyzer.infrastructure;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.melodev.reactivesteamanalyzer.domain.Game;
import com.melodev.reactivesteamanalyzer.domain.GameRepository;
import com.melodev.reactivesteamanalyzer.domain.exception.DatasetReadingError;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.util.function.Tuple2;

@Repository
@Slf4j(topic = "Repository")
public class GameFileRepository implements GameRepository {

    private final Resource gamesResource;
    private final CsvMapper mapper;
    private final CsvSchema schema;

    public GameFileRepository(@Value("${dataset.filePath}") Resource gamesResource) {
        this.gamesResource = gamesResource;
        this.mapper = new CsvMapper();
        this.mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        this.schema = CsvSchema.emptySchema().withHeader().withColumnSeparator(',');
    }


    @Override
    public Flux<Game> findAll() {
        Flux<GameCsv> daoList = Flux.using(
                        () -> mapper.readerFor(GameCsv.class)
                                .with(schema)
                                .<GameCsv>readValues(gamesResource.getInputStream()), // resource supplier
                        iterator -> Flux.fromIterable(() -> iterator), // source supplier
                        iterator -> {
                            try {
                                iterator.close(); // resource clean up
                            } catch (Exception ignored) {
                                // ignore error
                            }
                        }
                )
                .subscribeOn(Schedulers.boundedElastic()) // to avoid blocking main thread, exclusive executor service
                .doOnSubscribe((s) -> log.info("New Subscription for findAll started"))
                .doOnRequest(fetch -> log.info("Requesting {} lines from mapping iterator", fetch))
                .index()
                .doOnNext(gameCsvIndexed -> {
                    long index = gameCsvIndexed.getT1();
                    if (index % 10 == 0 && index > 0) {
                        log.info("Already read {} games from csv...", index);
                    }
                })
                .doOnComplete(() -> log.info("All csv was read successfully"))
                .doOnError(e -> log.error("Error reading games from csv: {}", e.getMessage(), e))
                .onErrorMap(throwable -> new DatasetReadingError(throwable.getMessage()))
                .map(Tuple2::getT2);

        return toDomain(daoList);
    }

    private Flux<Game> toDomain(Flux<GameCsv> daoList) {
        Logger mappingLogger = LoggerFactory.getLogger("Repository_toDomain");
        return daoList
                .publishOn(Schedulers.parallel()) // to use all the available threads to process
                .doOnSubscribe((s) -> mappingLogger.info("Subscription for toDomain started"))
                .doOnRequest(fetch -> mappingLogger.info("Requesting {} for mapping to domain", fetch))
                // prefetch per default 256 elements
                .flatMap(line ->
                        Mono.fromCallable(line::toDomain)
                                .log("Parsing")
                                .doOnNext(domain -> mappingLogger.debug("Parsed: {}", domain.appId()))
                                .onErrorResume(e -> {
                                    mappingLogger.debug("Error parsing CSV Line for ID {}: {}", line.id(), e.getMessage());
                                    return Mono.empty();
                                })
                )
                .doOnComplete(() -> mappingLogger.info("All gameCsv was mapped successfully"));
    }
}

