package com.codecraft.leaderboard;

import java.time.LocalDateTime;
import java.util.List;

public record SnapshotResponse(
        Long id,
        String label,
        String sort,
        LocalDateTime createdAt,
        Long createdBy,
        int totalStudents,
        List<SnapshotEntry> entries
) {
}