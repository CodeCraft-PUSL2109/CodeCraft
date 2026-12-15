package com.codecraft.ide.runner;

import com.codecraft.ide.config.IdeProperties;
import com.codecraft.ide.dto.RunResult;
import com.codecraft.ide.dto.RunStatus;
import com.codecraft.ide.exception.RunnerUnavailableException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class LocalJavaRunner implements CodeRunner {

    private final IdeProperties.Local config;
    private final Path java;
    private final Path javac;

    public LocalJavaRunner(IdeProperties.Local config) {
        this.config = config;
        Path bin = Path.of(System.getProperty("java.home"), "bin");
        String exe = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win") ? ".exe" : "";
        this.java = bin.resolve("java" + exe);
        this.javac = bin.resolve("javac" + exe);
    }

    @Override
    public String name() {
        return "local";
    }

    @Override
    public String javaVersion() {
        return hasRelease() ? config.javaRelease().trim() : Runtime.version().feature() + "";
    }

    @Override
    public ExecutionOutcome execute(String sourceCode, List<String> inputs) {
        if (!Files.isExecutable(javac)) {
            throw new RunnerUnavailableException("javac was not found in " + javac.getParent()
                    + ". Start ide-service with a JDK (not just a JRE), or set RUNNER_MODE=judge0.");
        }
        Path folder = null;
        try {
            folder = Files.createTempDirectory("codecraft-");
            Files.writeString(folder.resolve("Main.java"), sourceCode, StandardCharsets.UTF_8);
            Path noInput = Files.writeString(folder.resolve("no-input.txt"), "");

            ProcessExec.Output compile = ProcessExec.run(compileCommand(), folder, noInput,
                    Duration.ofSeconds(config.compileTimeoutSeconds()), config.maxOutputChars());
            if (compile.timedOut()) {
                return ExecutionOutcome.notCompiled("Compiling took longer than " + config.compileTimeoutSeconds()
                        + " seconds.", inputs.size());
            }
            if (compile.exitCode() != 0) {
                return ExecutionOutcome.notCompiled(compile.stderr() + compile.stdout(), inputs.size());
            }

            List<RunResult> runs = new ArrayList<>();
            for (int i = 0; i < inputs.size(); i++) {
                Path stdin = Files.writeString(folder.resolve("input-" + i + ".txt"), inputs.get(i), StandardCharsets.UTF_8);
                ProcessExec.Output run = ProcessExec.run(runCommand(), folder, stdin,
                        Duration.ofSeconds(config.timeLimitSeconds()), config.maxOutputChars());
                Files.deleteIfExists(stdin);
                runs.add(toRunResult(i, run));
            }
            return ExecutionOutcome.compiled(runs);
        } catch (IOException e) {
            throw new RunnerUnavailableException("Could not run the code: " + e.getMessage());
        } finally {
            deleteFolder(folder);
        }
    }

    RunResult toRunResult(int index, ProcessExec.Output run) {
        if (run.outputLimitExceeded()) {
            return new RunResult(index, RunStatus.OUTPUT_LIMIT_EXCEEDED, run.stdout(), run.stderr(), null, run.timeMs(),
                    "Your program printed more than " + config.maxOutputChars() + " characters, so it was stopped.");
        }
        if (run.timedOut()) {
            return new RunResult(index, RunStatus.TIME_LIMIT_EXCEEDED, run.stdout(), run.stderr(), null, run.timeMs(),
                    "Stopped after " + config.timeLimitSeconds() + " seconds. Is there a loop that never ends?");
        }
        if (run.exitCode() != 0) {
            return new RunResult(index, RunStatus.RUNTIME_ERROR, run.stdout(), run.stderr(), run.exitCode(), run.timeMs(),
                    "Your program stopped with an error (exit code " + run.exitCode() + "). See stderr.");
        }
        return new RunResult(index, RunStatus.OK, run.stdout(), run.stderr(), 0, run.timeMs(), null);
    }

    private List<String> compileCommand() {
        List<String> command = new ArrayList<>(List.of(javac.toString(),
                "-J-Xmx256m", "-J-XX:+UseSerialGC", "-J-XX:TieredStopAtLevel=1", "-J-XX:-UsePerfData",
                "-J-Duser.language=en", "-encoding", "UTF-8", "-proc:none", "-nowarn", "-Xmaxerrs", "20", "-d", "."));
        if (hasRelease()) {
            command.add("--release");
            command.add(config.javaRelease().trim());
        }
        command.add("Main.java");
        return command;
    }

    private List<String> runCommand() {
        return List.of(java.toString(),
                "-Xmx" + config.memoryMb() + "m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-XX:-UsePerfData",
                "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-Duser.language=en",
                "-cp", ".", "Main");
    }

    private boolean hasRelease() {
        return config.javaRelease() != null && !config.javaRelease().isBlank();
    }

    private static void deleteFolder(Path folder) {
        if (folder == null) {
            return;
        }
        try (Stream<Path> paths = Files.walk(folder)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException ignored) {
        }
    }
}
