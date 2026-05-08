package com.melodev.reactivesteamanalyzer.domain.exception;

public class DatasetNotFound extends RuntimeException {
    public DatasetNotFound(String message) {
        super(message);
    }
}
