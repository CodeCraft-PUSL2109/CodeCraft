package com.codecraft.grading.grading;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RuntimeErrors {

    private static final Pattern LINE_IN_MAIN = Pattern.compile("\\(Main\\.java:(\\d+)\\)");

    private RuntimeErrors() {
    }

    static String summarise(String stderr) {
        if (stderr == null || stderr.isBlank()) {
            return "the program stopped with an error.";
        }
        String first = "";
        for (String line : stderr.split("\\R")) {
            if (!line.isBlank()) {
                first = line.strip();
                break;
            }
        }
        first = first.replaceFirst("^Exception in thread \"[^\"]*\"\\s*", "");
        Matcher where = LINE_IN_MAIN.matcher(stderr);
        String result = where.find() ? first + " (line " + where.group(1) + ")" : first;
        return result.length() > 300 ? result.substring(0, 300) + "..." : result;
    }
}
