package com.codecraft.leaderboard;

import java.util.List;

public record SnapshotRankingData(
        String sort,
        String sortLabel,
        int totalStudents,
        List<SnapshotRankingEntry> entries,
        String notice
) {
}