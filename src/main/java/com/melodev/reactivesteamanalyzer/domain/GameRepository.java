package com.melodev.reactivesteamanalyzer.domain;
import com.melodev.reactivesteamanalyzer.infrastructure.SupportInfoCsv;
import reactor.core.publisher.Flux;

import java.util.List;

public interface GameRepository {
    Flux<Game> findAll();
    Flux<SupportInfoCsv> findSupportInfoBySteamAppIdList(List<Long> ids);
}
