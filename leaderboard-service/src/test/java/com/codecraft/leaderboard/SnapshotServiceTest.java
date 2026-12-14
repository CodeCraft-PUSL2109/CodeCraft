package com.codecraft.leaderboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SnapshotServiceTest {

    @Mock
    private SnapshotRepository repository;

    @Mock
    private RankingClient rankingClient;

    private SnapshotService snapshotService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        snapshotService = new SnapshotService(
                repository,
                rankingClient,
                objectMapper
        );
    }

    @Test
    void createSnapshotSuccessfully() {

        SnapshotRankingEntry entry = new SnapshotRankingEntry(
                1, 101L, "Student One", 950, 10
        );

        SnapshotRankingData ranking = new SnapshotRankingData(
                "score",
                "Highest Score",
                1,
                List.of(entry),
                null
        );

        when(rankingClient.getRanking("score"))
                .thenReturn(ranking);

        when(repository.save(any(Snapshot.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SnapshotRequest request =
                new SnapshotRequest("Test Snapshot", "score");

        SnapshotResponse response =
                snapshotService.createSnapshot(request, 7L);

        assertEquals("Test Snapshot", response.label());
        assertEquals("score", response.sort());
        assertEquals(7L, response.createdBy());
        assertEquals(1, response.totalStudents());
        assertEquals(1, response.entries().size());

        verify(rankingClient).getRanking("score");
        verify(repository).save(any(Snapshot.class));
    }

    @Test
    void getAllSnapshotsSuccessfully() {

        Snapshot snapshot = new Snapshot();

        snapshot.setId(1L);
        snapshot.setLabel("Test Snapshot");
        snapshot.setSort("score");
        snapshot.setCreatedAt(LocalDateTime.now());
        snapshot.setTotalStudents(5);

        when(repository.findAll(any(Sort.class)))
                .thenReturn(List.of(snapshot));

        List<SnapshotSummary> result =
                snapshotService.getAllSnapshots();

        assertEquals(1, result.size());
        assertEquals("Test Snapshot", result.get(0).label());
        assertEquals(5, result.get(0).totalStudents());

        verify(repository).findAll(any(Sort.class));
    }

    @Test
    void getSnapshotSuccessfully() throws Exception {

        Snapshot snapshot = new Snapshot();

        SnapshotEntry entry = new SnapshotEntry(
                1, 101L, "Student One", 950, 10
        );

        snapshot.setId(1L);
        snapshot.setLabel("Test Snapshot");
        snapshot.setSort("score");
        snapshot.setCreatedAt(LocalDateTime.now());
        snapshot.setCreatedBy(7L);
        snapshot.setTotalStudents(1);
        snapshot.setEntriesJson(
                objectMapper.writeValueAsString(List.of(entry))
        );

        when(repository.findById(1L))
                .thenReturn(Optional.of(snapshot));

        Optional<SnapshotResponse> result =
                snapshotService.getSnapshot(1L);

        assertTrue(result.isPresent());
        assertEquals("Test Snapshot", result.get().label());
        assertEquals(1, result.get().entries().size());
    }

    @Test
    void deleteSnapshotSuccessfully() {

        snapshotService.deleteSnapshot(1L);

        verify(repository).deleteById(1L);
    }
}