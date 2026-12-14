package com.codecraft.grading.model;

public final class Texts {

    private static final String MORE = "\n... (cut)";

    private Texts() {
    }

    public static String cut(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - MORE.length()) + MORE;
    }
}
