package com.codecraft.ide.service;

import com.codecraft.ide.config.IdeProperties;
import com.codecraft.ide.dto.ExecutionRequest;
import com.codecraft.ide.dto.ExecutionResponse;
import com.codecraft.ide.dto.RunResult;
import com.codecraft.ide.dto.RunStatus;
import com.codecraft.ide.exception.BadRequestException;
import com.codecraft.ide.exception.ServiceUnavailableException;
import com.codecraft.ide.runner.CodeRunner;
import com.codecraft.ide.runner.ExecutionOutcome;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExecutionServiceTest {

    private static IdeProperties properties(int maxConcurrent, int queueSeconds) {
        return new IdeProperties("local", maxConcurrent, queueSeconds,
                new IdeProperties.Local(5, 30, 128, 64000, "13"),
                new IdeProperties.Judge0("https://example.invalid", "", "host", 62, 5));
    }

    private static final class EchoRunner implements CodeRunner {
        final List<List<String>> calls = new ArrayList<>();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(0);

        @Override
        public ExecutionOutcome execute(String sourceCode, List<String> inputs) {
            calls.add(inputs);
            started.countDown();
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            List<RunResult> runs = new ArrayList<>();
            for (int i = 0; i < inputs.size(); i++) {
                runs.add(new RunResult(i, RunStatus.OK, inputs.get(i), "", 0, 1, null));
            }
            return ExecutionOutcome.compiled(runs);
        }

        @Override
        public String name() {
            return "echo";
        }

        @Override
        public String javaVersion() {
            return "13";
        }
    }

    @Test
    void noInputsMeansOneRunWithNothingTypedIn() {
        EchoRunner runner = new EchoRunner();
        ExecutionService service = new ExecutionService(runner, properties(2, 1));

        ExecutionResponse response = service.execute(new ExecutionRequest(null, "class Main {}", null));

        assertEquals(List.of(""), runner.calls.get(0));
        assertEquals("echo", response.runner());
        assertEquals(1, response.runs().size());
    }

    @Test
    void missingInputsCountAsEmptyAndHugeOnesAreRefused() {
        assertEquals(List.of("1", "", "3"), ExecutionService.normalise(Arrays.asList("1", null, "3")));

        String huge = "x".repeat(ExecutionService.MAX_INPUT_CHARS + 1);
        BadRequestException error = assertThrows(BadRequestException.class,
                () -> ExecutionService.normalise(List.of("ok", huge)));
        assertTrue(error.getMessage().startsWith("Input 2"));
    }

    @Test
    void whenEverySlotIsTakenTheNextRequestGetsABusyAnswer() throws Exception {
        EchoRunner runner = new EchoRunner();
        runner.release = new CountDownLatch(1);
        ExecutionService service = new ExecutionService(runner, properties(1, 1));

        Thread first = new Thread(() -> service.execute(new ExecutionRequest("java", "class Main {}", List.of("a"))));
        first.start();
        assertTrue(runner.started.await(5, TimeUnit.SECONDS));

        ServiceUnavailableException busy = assertThrows(ServiceUnavailableException.class,
                () -> service.execute(new ExecutionRequest("java", "class Main {}", List.of("b"))));
        assertTrue(busy.getMessage().contains("busy"));

        runner.release.countDown();
        first.join(5000);
        assertEquals("c", service.execute(new ExecutionRequest("java", "class Main {}", List.of("c"))).runs().get(0).stdout());
    }
}
