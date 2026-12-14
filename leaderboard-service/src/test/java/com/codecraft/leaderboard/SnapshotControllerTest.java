package com.codecraft.leaderboard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SnapshotControllerTest {

    private MockMvc mockMvc;

    @Mock
    private SnapshotService snapshotService;

    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);

        SnapshotController controller =
                new SnapshotController(snapshotService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    @Test
    void getAllSnapshotsShouldReturnEmptyList() throws Exception {
        when(snapshotService.getAllSnapshots())
                .thenReturn(List.of());

        mockMvc.perform(get("/leaderboard/snapshots"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getSnapshotShouldReturnNotFound() throws Exception {
        when(snapshotService.getSnapshot(999L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/leaderboard/snapshots/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createSnapshotWithoutUserIdShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(post("/leaderboard/snapshots")
                        .header("X-User-Role", "TUTOR"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createSnapshotWithStudentRoleShouldReturnForbidden()
            throws Exception {

        mockMvc.perform(post("/leaderboard/snapshots")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "STUDENT"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteSnapshotWithoutUserIdShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(delete("/leaderboard/snapshots/1")
                        .header("X-User-Role", "TUTOR"))
                .andExpect(status().isUnauthorized());
    }
}