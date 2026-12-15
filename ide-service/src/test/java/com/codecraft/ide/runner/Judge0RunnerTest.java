package com.codecraft.ide.runner;

import com.codecraft.ide.dto.RunResult;
import com.codecraft.ide.dto.RunStatus;
import com.codecraft.ide.exception.RunnerUnavailableException;
import com.codecraft.ide.runner.Judge0Runner.Judge0Result;
import com.codecraft.ide.runner.Judge0Runner.Judge0Status;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Judge0RunnerTest {

    private static String b64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static Judge0Result result(int statusId, String description, String stdout, String stderr) {
        return new Judge0Result("token-1", b64(stdout), b64(stderr), null, null, "0.123",
                new Judge0Status(statusId, description));
    }

    @Test
    void acceptedBecomesOkWithDecodedOutputAndTime() {
        RunResult run = Judge0Runner.toRunResult(0, result(3, "Accepted", "7\n", ""), 5);

        assertEquals(RunStatus.OK, run.status());
        assertEquals("7\n", run.stdout());
        assertEquals(123, run.timeMs());
    }

    @Test
    void timeLimitAndRuntimeErrorsAreMapped() {
        assertEquals(RunStatus.TIME_LIMIT_EXCEEDED, Judge0Runner.toRunResult(0, result(5, "Time Limit Exceeded", "", ""), 5).status());

        RunResult crash = Judge0Runner.toRunResult(1, result(11, "Runtime Error (NZEC)", "", "Exception in thread"), 5);
        assertEquals(RunStatus.RUNTIME_ERROR, crash.status());
        assertTrue(crash.message().contains("NZEC"));
        assertEquals(1, crash.index());
    }

    @Test
    void aCompilationErrorIsRecognised() {
        assertTrue(Judge0Runner.isCompileError(result(6, "Compilation Error", "", "")));
        assertFalse(Judge0Runner.isCompileError(result(3, "Accepted", "", "")));
    }

    @Test
    void problemsOnJudge0sSideAreNotTheStudentsFault() {
        assertThrows(RunnerUnavailableException.class, () -> Judge0Runner.toRunResult(0, result(13, "Internal Error", "", ""), 5));
        assertThrows(RunnerUnavailableException.class, () -> Judge0Runner.toRunResult(0, result(1, "In Queue", "", ""), 5));
        assertThrows(RunnerUnavailableException.class, () -> Judge0Runner.toRunResult(0, null, 5));
    }

    @Test
    void longBase64SplitOverLinesIsDecoded() {
        String encoded = b64("a fairly long line of output that Judge0 may wrap");
        String wrapped = encoded.substring(0, 20) + "\n" + encoded.substring(20);

        assertEquals("a fairly long line of output that Judge0 may wrap", Judge0Runner.decode(wrapped));
    }
}
