package com.melodev.reactivesteamanalyzer.infrastructure;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.melodev.reactivesteamanalyzer.domain.Game;
import com.melodev.reactivesteamanalyzer.domain.GameRepository;
import com.melodev.reactivesteamanalyzer.domain.exception.DatasetReadingError;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.util.function.Tuple2;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
@Slf4j
public class GameFileRepository implements GameRepository {

    private final Resource gamesResource;
    private final Resource supportResource;
    private final CsvMapper mapper;
    private final CsvSchema schema;

    private static final Marker REPO = MarkerFactory.getMarker("findAll");
    private static final Marker TO_DOMAIN = MarkerFactory.getMarker("ToGameDomain");
    private static final Marker SUPPORT = MarkerFactory.getMarker("FindSupportInfo");

    public GameFileRepository(
            @Value("${dataset.filePath}") Resource gamesResource,
            @Value("${dataset.support.filePath}") Resource supportResource) {
        this.gamesResource = gamesResource;
        this.supportResource = supportResource;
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
                .doOnSubscribe(s -> log.info(REPO, "New Subscription for findAll started"))
                .doOnRequest(fetch -> log.debug(REPO, "Requesting {} lines from mapping iterator", fetch))
                .index()
                .doOnNext(gameCsvIndexed -> {
                    long index = gameCsvIndexed.getT1();
                    if (index % 10 == 0 && index > 0) {
                        log.info(REPO, "Already read {} games from csv...", index);
                    }
                })
                .doOnComplete(() -> log.info(REPO, "All csv was read successfully"))
                .doOnError(e -> log.error(REPO, "Error reading games from csv: {}", e.getMessage(), e))
                .onErrorMap(throwable -> new DatasetReadingError(throwable.getMessage()))
                .map(Tuple2::getT2);

        return toDomain(daoList);
    }

    private Flux<Game> toDomain(Flux<GameCsv> daoList) {
        return daoList
                .publishOn(Schedulers.parallel()) // to use all the available threads to process
                .doOnSubscribe(s -> log.info(TO_DOMAIN, "Subscription for toDomain started"))
                .doOnRequest(fetch -> log.debug(TO_DOMAIN, "Requesting {} for mapping to domain", fetch))
                // prefetch per default 256 elements, concurrent 32 per default
                .flatMap(line ->
                        Mono.fromCallable(line::toDomain)
                                .onErrorResume(e -> {
                                    log.warn(TO_DOMAIN, "Error parsing CSV Line for ID {}: {}", line.id(), e.getMessage());
                                    return Mono.empty();
                                })
                )
                .doOnComplete(() -> log.info(TO_DOMAIN, "Mapping to Domain process finished successfully"));
    }

    @Override
    public Flux<SupportInfoCsv> findSupportInfoBySteamAppIdList(List<Long> ids) {
        Set<String> strIds = ids.stream().map(String::valueOf).collect(Collectors.toSet());
        // Alternative: wrap in Flux.defer, remove from Set already founded ones, on error Return default List with remainings

        return Flux.using(
                        () -> mapper.readerFor(SupportInfoCsv.class).with(schema).<SupportInfoCsv>readValues(supportResource.getInputStream()),
                        iterator -> Flux.fromIterable(() -> iterator),
                        iterator -> {
                            try {
                                iterator.close();
                            } catch (Exception ignored) {
                                // ignore error
                            }
                        }
                )
                .subscribeOn(Schedulers.boundedElastic())
                .filter(info -> strIds.contains(info.id()))
                .take(ids.size()) // Stop reading after finding all requested IDs, take n and cancel upstream
                .doOnNext(info -> log.info(SUPPORT, "Found support info for ID {}", info.id()))
                .doOnSubscribe(s -> log.info(SUPPORT, "Starting support info scan for {} IDs", ids.size()))
                .doOnComplete(() -> log.info(SUPPORT, "Support info scan completed"))
                .doOnError(e -> log.error(SUPPORT, "Error reading support info: {}", e.getMessage(), e))
                .onErrorResume(e -> Flux.fromIterable(SupportInfoCsv.defaultErrorList(strIds)));
    }
}

