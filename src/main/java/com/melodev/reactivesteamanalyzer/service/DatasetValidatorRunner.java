package com.melodev.reactivesteamanalyzer.service;

import com.melodev.reactivesteamanalyzer.domain.DatasetNotFound;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.nio.file.Files;
import java.nio.file.Paths;

@Component
@Order(1)
@Slf4j
public class DatasetValidatorRunner implements CommandLineRunner {

    @Value("${dataset.filePath}")
    private String filePath;
    @Value("${dataset.support.filePath}")
    private String fileSupportPath;


    @Override
    public void run(String... args) {
        validateFileExists(filePath, "Principal");
        validateFileExists(fileSupportPath, "Support");

        log.info("All Dataset exists!");
    }

    private void validateFileExists(String filePath, String type) {
        log.info("Validating {} dataset exists in: {}", type, filePath);
        if (filePath == null || !Files.exists(Paths.get(filePath))) {
            DatasetNotFound error = new DatasetNotFound(type + " Dataset not found in path: " + filePath);
            log.error(error.getMessage());
            log.info("Review how to retrieve the dataset in README.md");
            throw error;
        }

        log.info("{} Dataset exists!", type);
    }

    public void alternative() {
        Mono.fromCallable(() -> Paths.get(filePath))
                .filter(Files::exists)
                .switchIfEmpty(Mono.error(new DatasetNotFound("Not found: " + filePath)))
                .doOnError(e -> log.error(e.getMessage()))
                .block();
    }
}
