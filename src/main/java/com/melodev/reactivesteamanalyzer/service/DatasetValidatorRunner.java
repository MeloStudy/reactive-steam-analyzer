package com.melodev.reactivesteamanalyzer.service;

import com.melodev.reactivesteamanalyzer.domain.exception.DatasetNotFound;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@Order(1)
@Slf4j(topic = "Dataset Validator")
public class DatasetValidatorRunner implements CommandLineRunner {

    @Value("${dataset.filePath}")
    private Resource dataResource;
    @Value("${dataset.support.filePath}")
    private Resource supportResource;


    @Override
    public void run(String... args) {
        log.info("============Dataset Validator Start============");
        validateFileExists(dataResource, "Principal");
        validateFileExists(supportResource, "Support");

        log.info("All Dataset exists!");
    }

    private void validateFileExists(Resource resource, String type) {
        log.info("Validating {} dataset exists in: {}", type, resource.getDescription());
        if (!resource.exists()) {
            DatasetNotFound error = new DatasetNotFound(type + " Dataset not found in path: " + resource.getDescription());
            log.error(error.getMessage());
            log.info("Review how to retrieve the dataset in README.md");
            throw error;
        }

        log.info("{} Dataset exists!", type);
    }

    private void alternative(Resource resource) {
        Mono.fromCallable(resource::exists)
                .filter(exists -> exists)
                .switchIfEmpty(Mono.error(new DatasetNotFound("Not found: " + dataResource)))
                .doOnError(e -> log.error(e.getMessage()))
                .block();
    }
}
