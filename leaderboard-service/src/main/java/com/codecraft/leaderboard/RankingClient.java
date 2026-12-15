package com.codecraft.leaderboard;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RankingClient {

    private final RestClient restClient;

    public RankingClient(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("http://localhost:8085")
                .build();
    }

    public SnapshotRankingData getRanking(String sort) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/leaderboard")
                        .queryParam("sort", sort)
                        .queryParam("limit", 100)
                        .build())
                .retrieve()
                .body(SnapshotRankingData.class);
    }
}
