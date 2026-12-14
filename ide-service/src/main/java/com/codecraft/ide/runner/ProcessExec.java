package com.codecraft.ide.runner;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

final class ProcessExec {

    private static final List<String> KEPT_VARIABLES = List.of("PATH", "SystemRoot", "SYSTEMROOT", "TEMP", "TMP", "TMPDIR", "LANG");

    private ProcessExec() {
    }

    record Output(int exitCode, String stdout, String stderr, boolean timedOut, boolean outputLimitExceeded, long timeMs) {
    }

    static Output run(List<String> command, Path workDir, Path stdinFile, Duration timeLimit, int maxOutputBytes)
            throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command)
                .directory(workDir.toFile())
                .redirectInput(stdinFile.toFile());
        keepOnlySafeVariables(builder.environment());

        long start = System.nanoTime();
        Process process = builder.start();
        Collector out = new Collector(process.getInputStream(), maxOutputBytes, () -> kill(process));
        Collector err = new Collector(process.getErrorStream(), maxOutputBytes, () -> kill(process));
        Thread outThread = startDaemon(out, "run-stdout");
        Thread errThread = startDaemon(err, "run-stderr");

        boolean finished;
        try {
            finished = process.waitFor(timeLimit.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                kill(process);
                process.waitFor(2, TimeUnit.SECONDS);
            }
            outThread.join(2000);
            errThread.join(2000);
        } catch (InterruptedException e) {
            kill(process);
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while the program was running.", e);
        }
        long millis = (System.nanoTime() - start) / 1_000_000;
        boolean outputLimit = out.overflowed() || err.overflowed();
        int exitCode = process.isAlive() ? -1 : process.exitValue();
        return new Output(exitCode, out.text(), err.text(), !finished && !outputLimit, outputLimit, millis);
    }

    private static void keepOnlySafeVariables(Map<String, String> environment) {
        Map<String, String> kept = new HashMap<>();
        for (String name : KEPT_VARIABLES) {
            String value = environment.get(name);
            if (value != null) {
                kept.put(name, value);
            }
        }
        environment.clear();
        environment.putAll(kept);
    }

    private static void kill(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    private static Thread startDaemon(Runnable task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    private static final class Collector implements Runnable {
        private final InputStream in;
        private final int maxBytes;
        private final Runnable onOverflow;
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        private volatile boolean overflowed;

        Collector(InputStream in, int maxBytes, Runnable onOverflow) {
            this.in = in;
            this.maxBytes = maxBytes;
            this.onOverflow = onOverflow;
        }

        @Override
        public void run() {
            byte[] chunk = new byte[8192];
            try (InputStream stream = in) {
                int n;
                while ((n = stream.read(chunk)) != -1) {
                    boolean overflowNow = false;
                    synchronized (buffer) {
                        int room = maxBytes - buffer.size();
                        if (room > 0) {
                            buffer.write(chunk, 0, Math.min(n, room));
                        }
                        if (n > room && !overflowed) {
                            overflowed = true;
                            overflowNow = true;
                        }
                    }
                    if (overflowNow) {
                        onOverflow.run();
                    }
                }
            } catch (IOException ignored) {
            }
        }

        boolean overflowed() {
            return overflowed;
        }

        String text() {
            synchronized (buffer) {
                return buffer.toString(StandardCharsets.UTF_8);
            }
        }
    }
}
