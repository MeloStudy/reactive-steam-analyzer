package com.melodev.reactivesteamanalyzer.infrastructure;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Set;

public record SupportInfoCsv(
        @JsonProperty("steam_appid") String id,
        String website
) {
    public static List<SupportInfoCsv> defaultErrorList(Set<String> ids) {
        return ids.stream()
                .map(id -> new SupportInfoCsv(id, "Error Reading File"))
                .toList();
    }
}
