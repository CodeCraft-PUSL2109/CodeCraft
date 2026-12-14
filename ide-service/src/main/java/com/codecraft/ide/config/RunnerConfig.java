package com.codecraft.ide.config;

import com.codecraft.ide.runner.CodeRunner;
import com.codecraft.ide.runner.Judge0Runner;
import com.codecraft.ide.runner.LocalJavaRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RunnerConfig {

    private static final Logger log = LoggerFactory.getLogger(RunnerConfig.class);

    @Bean
    public CodeRunner codeRunner(IdeProperties properties) {
        if ("judge0".equalsIgnoreCase(properties.runner())) {
            String key = properties.judge0().apiKey();
            if (key == null || key.isBlank()) {
                log.warn("RUNNER_MODE=judge0 but JUDGE0_API_KEY is empty, so runs will fail on RapidAPI.");
            }
            log.info("Code will run on Judge0 at {}", properties.judge0().url());
            return new Judge0Runner(properties.judge0());
        }
        log.warn("Code will run inside this service with the local JDK (RUNNER_MODE=local). There is no sandbox, "
                + "so only run code you trust, or use RUNNER_MODE=judge0.");
        return new LocalJavaRunner(properties.local());
    }
}
