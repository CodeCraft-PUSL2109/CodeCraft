package com.codecraft.ide.runner;

import com.codecraft.ide.config.IdeProperties;
import com.codecraft.ide.dto.RunResult;
import com.codecraft.ide.dto.RunStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalJavaRunnerTest {

    private final LocalJavaRunner runner = new LocalJavaRunner(new IdeProperties.Local(2, 30, 128, 2000, "13"));

    private static String program(String mainBody) {
        return "import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n"
                + mainBody + "\n    }\n}\n";
    }

    @Test
    void runsAProgramAndReturnsWhatItPrinted() {
        ExecutionOutcome outcome = runner.execute(program("System.out.println(\"Hello, CodeCraft!\");"), List.of(""));

        assertTrue(outcome.compiled());
        RunResult run = outcome.runs().get(0);
        assertEquals(RunStatus.OK, run.status());
        assertEquals("Hello, CodeCraft!", run.stdout().strip());
        assertEquals(0, run.exitCode());
    }

    @Test
    void compilesOnceAndRunsOncePerInput() {
        ExecutionOutcome outcome = runner.execute(
                program("Scanner in = new Scanner(System.in); System.out.println(in.nextInt() + in.nextInt());"),
                List.of("3 4", "10\n-2", "-5 -6"));

        assertEquals(3, outcome.runs().size());
        assertEquals("7", outcome.runs().get(0).stdout().strip());
        assertEquals("8", outcome.runs().get(1).stdout().strip());
        assertEquals("-11", outcome.runs().get(2).stdout().strip());
        assertEquals(2, outcome.runs().get(2).index());
    }

    @Test
    void aCompileErrorIsReportedWithItsLineNumberAndNothingRuns() {
        ExecutionOutcome outcome = runner.execute(program("int x = 1\nSystem.out.println(x);"), List.of("", ""));

        assertFalse(outcome.compiled());
        assertTrue(outcome.compileOutput().contains("Main.java:4"), outcome.compileOutput());
        assertTrue(outcome.compileOutput().contains("';' expected"), outcome.compileOutput());
        assertEquals(2, outcome.runs().size());
        assertEquals(RunStatus.NOT_RUN, outcome.runs().get(1).status());
    }

    @Test
    void codeIsCompiledForTheConfiguredJavaVersion() {
        ExecutionOutcome outcome = runner.execute(
                "public class Main { record Point(int x) { } public static void main(String[] a) { } }", List.of(""));

        assertFalse(outcome.compiled());
        assertTrue(outcome.compileOutput().contains("records are not supported"), outcome.compileOutput());
    }

    @Test
    void anExceptionIsARuntimeErrorWithTheStackTraceInStderr() {
        ExecutionOutcome outcome = runner.execute(program("int zero = 0; System.out.println(5 / zero);"), List.of(""));

        RunResult run = outcome.runs().get(0);
        assertEquals(RunStatus.RUNTIME_ERROR, run.status());
        assertTrue(run.stderr().contains("ArithmeticException"), run.stderr());
        assertEquals(1, run.exitCode());
    }

    @Test
    void readingMoreInputThanThereIsFailsInsteadOfWaitingForever() {
        ExecutionOutcome outcome = runner.execute(
                program("Scanner in = new Scanner(System.in); System.out.println(in.nextInt());"), List.of(""));

        RunResult run = outcome.runs().get(0);
        assertEquals(RunStatus.RUNTIME_ERROR, run.status());
        assertTrue(run.stderr().contains("NoSuchElementException"), run.stderr());
    }

    @Test
    void anEndlessLoopIsStoppedAtTheTimeLimit() {
        ExecutionOutcome outcome = runner.execute(program("while (true) { }"), List.of(""));

        RunResult run = outcome.runs().get(0);
        assertEquals(RunStatus.TIME_LIMIT_EXCEEDED, run.status());
        assertNull(run.exitCode());
        assertTrue(run.timeMs() >= 2000 && run.timeMs() < 8000, "took " + run.timeMs() + " ms");
    }

    @Test
    void aProgramThatPrintsTooMuchIsStopped() {
        ExecutionOutcome outcome = runner.execute(program("while (true) { System.out.println(\"spam spam spam\"); }"), List.of(""));

        RunResult run = outcome.runs().get(0);
        assertEquals(RunStatus.OUTPUT_LIMIT_EXCEEDED, run.status());
        assertTrue(run.stdout().length() <= 2000);
        assertTrue(run.timeMs() < 2000, "should stop long before the time limit, took " + run.timeMs() + " ms");
    }

    @Test
    void theProgramCannotSeeThisServicesEnvironmentVariables() {
        ExecutionOutcome outcome = runner.execute(
                program("System.out.println(System.getenv(\"JAVA_TOOL_OPTIONS\") + \" \" + System.getenv(\"JUDGE0_API_KEY\") + \" \" + (System.getenv().size() <= 7));"),
                List.of(""));

        assertEquals("null null true", outcome.runs().get(0).stdout().strip());
    }
}
