package com.codecraft.grading.grading;

import com.codecraft.grading.dto.CheckResult;
import com.codecraft.grading.dto.remote.ExecutionResponse;
import com.codecraft.grading.dto.remote.ExecutionResponse.RunResult;
import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.dto.remote.GradingSpec.OutputMatchMode;
import com.codecraft.grading.dto.remote.GradingSpec.TestCaseSpec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutputMatchStrategyTest {

    private static final List<TestCaseSpec> TESTS = List.of(
            new TestCaseSpec("3 4", "7", false),
            new TestCaseSpec("-5 -6", "-11", true));

    private final OutputMatchStrategy strategy = new OutputMatchStrategy();

    private static GradingSpec spec(OutputMatchMode mode) {
        return new GradingSpec(2L, "Add two numbers", mode, TESTS, List.of());
    }

    private static RunResult ok(int index, String stdout) {
        return new RunResult(index, "OK", stdout, "", 0, 50, null);
    }

    private List<CheckResult> evaluate(ExecutionResponse execution) {
        return strategy.evaluate(new GradingContext(spec(OutputMatchMode.EXACT), "code", execution));
    }

    @Test
    void rightAndWrongOutputs() {
        List<CheckResult> checks = evaluate(new ExecutionResponse("java", "local", true, null,
                List.of(ok(0, "7\n"), ok(1, "11\n"))));

        assertTrue(checks.get(0).passed());
        assertEquals("Test 1", checks.get(0).label());
        assertEquals("7\n", checks.get(0).actual());
        assertFalse(checks.get(1).passed());
        assertEquals("Wrong output.", checks.get(1).message());
    }

    @Test
    void hiddenTestsNeverRevealTheirData() {
        List<CheckResult> checks = evaluate(new ExecutionResponse("java", "local", true, null,
                List.of(ok(0, "7"), new RunResult(1, "RUNTIME_ERROR", "", "Exception in thread \"main\" java.lang.Error: -5 -6", 1, 5, null))));

        CheckResult hidden = checks.get(1);
        assertTrue(hidden.hidden());
        assertEquals("Hidden test 1", hidden.label());
        assertNull(hidden.input());
        assertNull(hidden.expected());
        assertNull(hidden.actual());
        assertEquals("Runtime error.", hidden.message());
    }

    @Test
    void aVisibleRuntimeErrorExplainsWhatHappenedAndWhere() {
        String stderr = "Exception in thread \"main\" java.lang.ArithmeticException: / by zero\n\tat Main.main(Main.java:6)\n";
        List<CheckResult> checks = evaluate(new ExecutionResponse("java", "local", true, null,
                List.of(new RunResult(0, "RUNTIME_ERROR", "", stderr, 1, 5, null), ok(1, "-11"))));

        assertEquals("Runtime error: java.lang.ArithmeticException: / by zero (line 6)", checks.get(0).message());
        assertTrue(checks.get(1).passed());
    }

    @Test
    void nothingPassesWhenTheCodeDidNotCompile() {
        List<CheckResult> checks = evaluate(new ExecutionResponse("java", "local", false, "Main.java:3: error", List.of()));

        assertEquals(2, checks.size());
        assertFalse(checks.get(0).passed());
        assertTrue(checks.get(0).message().contains("did not compile"));
    }

    @Test
    void timeLimitIsExplained() {
        List<CheckResult> checks = evaluate(new ExecutionResponse("java", "local", true, null,
                List.of(new RunResult(0, "TIME_LIMIT_EXCEEDED", "", "", null, 5000, null), ok(1, "-11"))));

        assertTrue(checks.get(0).message().startsWith("Time limit exceeded"));
    }

    @Test
    void theLessonsMatchModeIsUsed() {
        GradingSpec ignoreCase = new GradingSpec(3L, "Even or odd", OutputMatchMode.IGNORE_CASE,
                List.of(new TestCaseSpec("4", "Even", false)), List.of());

        List<CheckResult> checks = strategy.evaluate(new GradingContext(ignoreCase, "code",
                new ExecutionResponse("java", "local", true, null, List.of(ok(0, "even")))));

        assertTrue(checks.get(0).passed());
    }
}
