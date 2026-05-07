package com.melodev.reactivesteamanalyzer.infrastructure;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.melodev.reactivesteamanalyzer.domain.Game;
import com.melodev.reactivesteamanalyzer.domain.GameRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Slf4j
@Repository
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
        return Flux.using(
                        () -> mapper.readerFor(GameCsv.class)
                                .with(schema)
                                .<GameCsv>readValues(gamesResource.getInputStream()), // resource supplier
                        iterator -> Flux.fromIterable(() -> iterator), // source supplier
                        iterator -> {
                            try {
                                iterator.close();
                            } catch (Exception ignored) {
                                // ignore error
                            }
                        }
                )
                .log("Reading")
                //.subscribeOn(Schedulers.boundedElastic()) // Evaluate for Blocking I/O
                .publishOn(Schedulers.parallel())
                .flatMap(line ->
                        Mono.fromCallable(line::toDomain)
                                .log("Parsing")
                                .doOnNext(domain -> log.debug("Parsed: {}", domain.appId()))
                                .onErrorResume(e -> {
                                    log.debug("Error parsing CSV Line for ID {}: {}", line.id(), e.getMessage());
                                    return Mono.empty();
                                })
                ); // prefetch per default 256 elements
    }
}
