package com.melodev.reactivesteamanalyzer.domain;

public class DatasetNotFound extends RuntimeException {
    public DatasetNotFound(String message) {
        super(message);
    }
}
