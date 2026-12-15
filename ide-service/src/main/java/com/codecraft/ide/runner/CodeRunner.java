package com.codecraft.ide.runner;

import java.util.List;

public interface CodeRunner {

    ExecutionOutcome execute(String sourceCode, List<String> inputs);

    String name();

    String javaVersion();
}
