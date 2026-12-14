package com.codecraft.leaderboard;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/leaderboard/snapshots")
public class SnapshotController {

    private final SnapshotService snapshotService;

    public SnapshotController(SnapshotService snapshotService) {
        this.snapshotService = snapshotService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SnapshotResponse createSnapshot(
            @Valid @RequestBody(required = false) SnapshotRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        if (!"TUTOR".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (request == null) {
            request = new SnapshotRequest(null, null);
        }

        return snapshotService.createSnapshot(request, userId);
    }

    @GetMapping
    public List<SnapshotSummary> getAllSnapshots() {
        return snapshotService.getAllSnapshots();
    }

    @GetMapping("/{id}")
    public SnapshotResponse getSnapshot(@PathVariable Long id) {
        return snapshotService.getSnapshot(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSnapshot(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        if (!"TUTOR".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (snapshotService.getSnapshot(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        snapshotService.deleteSnapshot(id);
    }
}