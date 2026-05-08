package com.melodev.reactivesteamanalyzer.domain.exception;

public class DatasetReadingError extends RuntimeException {
    public DatasetReadingError(String message) {
        super(message);
    }
}
