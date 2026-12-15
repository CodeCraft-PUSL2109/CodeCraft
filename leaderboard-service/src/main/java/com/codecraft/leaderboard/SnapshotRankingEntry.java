package com.codecraft.leaderboard;

public record SnapshotRankingEntry(
        int rank,
        Long userId,
        String displayName,
        int totalScore,
        int lessonsPassed
) {
}