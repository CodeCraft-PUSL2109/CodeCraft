package com.codecraft.gateway.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestLogTest {

    @Test
    void aSafeIdFromTheCallerIsKept() {
        assertEquals("abc12345-ffff", RequestLog.pickId("abc12345-ffff"));
    }

    @Test
    void aMissingOrUnsafeIdIsReplaced() {
        String fresh = RequestLog.pickId(null);
        assertTrue(fresh.matches("[0-9a-f]{8}"), fresh);

        String injected = "x\n[00000000] GET /admin -> 200";
        assertNotEquals(injected, RequestLog.pickId(injected));
        assertNotEquals("short", RequestLog.pickId("short"));
    }

    @Test
    void theLogLineHasEverythingOnOneLine() {
        assertEquals("[a1b2c3d4] POST /api/submissions -> 201 (1830 ms)",
                RequestLog.line("a1b2c3d4", "POST", "/api/submissions", 201, 1830));
        assertEquals("[a1b2c3d4] GET /api/lessons -> no status (3 ms)",
                RequestLog.line("a1b2c3d4", "GET", "/api/lessons", 0, 3));
    }
}
