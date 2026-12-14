package com.codecraft.leaderboard;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SnapshotService {

    private final SnapshotRepository repository;
    private final RankingClient rankingClient;
    private final ObjectMapper objectMapper;

    public SnapshotService(
            SnapshotRepository repository,
            RankingClient rankingClient,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.rankingClient = rankingClient;
        this.objectMapper = objectMapper;
    }

    public List<SnapshotSummary> getAllSnapshots() {

        return repository.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt")
        ).stream().map(snapshot -> new SnapshotSummary(
                snapshot.getId(),
                snapshot.getLabel(),
                snapshot.getSort(),
                snapshot.getCreatedAt(),
                snapshot.getTotalStudents()
        )).toList();
    }

    public Optional<SnapshotResponse> getSnapshot(Long id) {

        return repository.findById(id)
                .map(this::convertToResponse);
    }

    public void deleteSnapshot(Long id) {
        repository.deleteById(id);
    }

    public SnapshotResponse createSnapshot(
            SnapshotRequest request,
            Long createdBy
    ) {

        String sort = request.sort() == null
                ? "score"
                : request.sort();

        SnapshotRankingData ranking = rankingClient.getRanking(sort);

        List<SnapshotEntry> entries = ranking.entries().stream()
                .limit(100)
                .map(entry -> new SnapshotEntry(
                        entry.rank(),
                        entry.userId(),
                        entry.displayName(),
                        entry.totalScore(),
                        entry.lessonsPassed()
                ))
                .toList();

        Snapshot snapshot = new Snapshot();

        String label = request.label();

        if (label == null || label.isBlank()) {
            label = "Snapshot " + LocalDate.now();
        }

        snapshot.setLabel(label);
        snapshot.setSort(sort);
        snapshot.setCreatedAt(LocalDateTime.now());
        snapshot.setCreatedBy(createdBy);
        snapshot.setTotalStudents(ranking.totalStudents());

        try {
            snapshot.setEntriesJson(
                    objectMapper.writeValueAsString(entries)
            );
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Could not save snapshot entries");
        }

        Snapshot savedSnapshot = repository.save(snapshot);

        return convertToResponse(savedSnapshot);
    }

    private SnapshotResponse convertToResponse(Snapshot snapshot) {

        try {
            List<SnapshotEntry> entries = objectMapper.readValue(
                    snapshot.getEntriesJson(),
                    new TypeReference<List<SnapshotEntry>>() {}
            );

            return new SnapshotResponse(
                    snapshot.getId(),
                    snapshot.getLabel(),
                    snapshot.getSort(),
                    snapshot.getCreatedAt(),
                    snapshot.getCreatedBy(),
                    snapshot.getTotalStudents(),
                    entries
            );

        } catch (JsonProcessingException e) {
            throw new RuntimeException("Could not read snapshot entries");
        }
    }
}