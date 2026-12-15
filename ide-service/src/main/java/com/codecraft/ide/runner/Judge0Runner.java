package com.codecraft.ide.runner;

import com.codecraft.ide.config.IdeProperties;
import com.codecraft.ide.dto.RunResult;
import com.codecraft.ide.dto.RunStatus;
import com.codecraft.ide.exception.RunnerUnavailableException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class Judge0Runner implements CodeRunner {

    private final IdeProperties.Judge0 config;
    private final RestClient http;

    public Judge0Runner(IdeProperties.Judge0 config) {
        this.config = config;
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(30));
        RestClient.Builder builder = RestClient.builder().requestFactory(factory);
        if (config.apiKey() != null && !config.apiKey().isBlank()) {
            builder.defaultHeader("X-RapidAPI-Key", config.apiKey())
                    .defaultHeader("X-RapidAPI-Host", config.rapidApiHost());
        }
        this.http = builder.build();
    }

    @Override
    public String name() {
        return "judge0";
    }

    @Override
    public String javaVersion() {
        return config.languageId() == 62 ? "13" : "Judge0 language " + config.languageId();
    }

    @Override
    public ExecutionOutcome execute(String sourceCode, List<String> inputs) {
        List<RunResult> runs = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            Judge0Result result = submit(sourceCode, inputs.get(i));
            if (isCompileError(result)) {
                return ExecutionOutcome.notCompiled(decode(result.compileOutput()), inputs.size());
            }
            runs.add(toRunResult(i, result, config.timeLimitSeconds()));
        }
        return ExecutionOutcome.compiled(runs);
    }

    private Judge0Result submit(String sourceCode, String input) {
        try {
            Submission submission = new Submission(config.languageId(), encode(sourceCode), encode(input),
                    config.timeLimitSeconds());
            Judge0Result result = http.post()
                    .uri(baseUrl() + "/submissions?base64_encoded=true&wait=true")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(submission)
                    .retrieve()
                    .body(Judge0Result.class);
            return waitUntilFinished(result);
        } catch (RestClientResponseException e) {
            throw new RunnerUnavailableException(explain(e.getStatusCode().value()));
        } catch (RestClientException e) {
            throw new RunnerUnavailableException("Could not reach Judge0: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RunnerUnavailableException("Interrupted while waiting for Judge0.");
        }
    }

    private Judge0Result waitUntilFinished(Judge0Result result) throws InterruptedException {
        for (int attempt = 0; attempt < 15 && result != null && result.isPending() && result.token() != null; attempt++) {
            Thread.sleep(1000);
            result = http.get()
                    .uri(baseUrl() + "/submissions/" + result.token() + "?base64_encoded=true")
                    .retrieve()
                    .body(Judge0Result.class);
        }
        return result;
    }

    static boolean isCompileError(Judge0Result result) {
        return result != null && result.status() != null && Integer.valueOf(6).equals(result.status().id());
    }

    static RunResult toRunResult(int index, Judge0Result result, int timeLimitSeconds) {
        if (result == null || result.status() == null || result.status().id() == null) {
            throw new RunnerUnavailableException("Judge0 sent back an empty answer.");
        }
        String stdout = decode(result.stdout());
        String stderr = decode(result.stderr());
        String message = decode(result.message()).strip();
        long millis = parseMillis(result.time());
        int id = result.status().id();
        if (id == 3 || id == 4) {
            return new RunResult(index, RunStatus.OK, stdout, stderr, 0, millis, null);
        }
        if (id == 5) {
            return new RunResult(index, RunStatus.TIME_LIMIT_EXCEEDED, stdout, stderr, null, millis,
                    "Stopped after " + timeLimitSeconds + " seconds. Is there a loop that never ends?");
        }
        if (id >= 7 && id <= 12) {
            return new RunResult(index, RunStatus.RUNTIME_ERROR, stdout, stderr, null, millis,
                    "Your program stopped with an error (" + result.status().description() + "). See stderr.");
        }
        if (id == 1 || id == 2) {
            throw new RunnerUnavailableException("Judge0 is busy right now. Please try again in a moment.");
        }
        throw new RunnerUnavailableException("Judge0 problem: " + result.status().description()
                + (message.isEmpty() ? "" : " (" + message + ")"));
    }

    private static String explain(int httpStatus) {
        switch (httpStatus) {
            case 401:
            case 403:
                return "Judge0 refused the API key. Check JUDGE0_API_KEY and that you subscribed to Judge0 CE on RapidAPI.";
            case 429:
                return "Judge0 limit reached (the free plan allows 50 runs a day). Try later, or use RUNNER_MODE=local.";
            default:
                return "Judge0 answered with HTTP " + httpStatus + ".";
        }
    }

    private static long parseMillis(String seconds) {
        try {
            return seconds == null ? 0 : Math.round(Double.parseDouble(seconds) * 1000);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String baseUrl() {
        String url = config.url();
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String encode(String text) {
        return Base64.getEncoder().encodeToString((text == null ? "" : text).getBytes(StandardCharsets.UTF_8));
    }

    static String decode(String base64) {
        if (base64 == null || base64.isBlank()) {
            return "";
        }
        return new String(Base64.getMimeDecoder().decode(base64), StandardCharsets.UTF_8);
    }

    public record Submission(
            @JsonProperty("language_id") int languageId,
            @JsonProperty("source_code") String sourceCode,
            String stdin,
            @JsonProperty("cpu_time_limit") int cpuTimeLimit) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Judge0Result(
            String token,
            String stdout,
            String stderr,
            @JsonProperty("compile_output") String compileOutput,
            String message,
            String time,
            Judge0Status status) {

        boolean isPending() {
            return status != null && status.id() != null && (status.id() == 1 || status.id() == 2);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Judge0Status(Integer id, String description) {
    }
}
