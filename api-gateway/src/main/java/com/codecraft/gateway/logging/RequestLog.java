package com.codecraft.gateway.logging;

import java.util.UUID;
import java.util.regex.Pattern;

public final class RequestLog {

    public static final String HEADER = "X-Request-Id";

    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9-]{8,64}");

    private RequestLog() {
    }

    public static String pickId(String incoming) {
        if (incoming != null && SAFE_ID.matcher(incoming).matches()) {
            return incoming;
        }
        return UUID.randomUUID().toString().substring(0, 8);
    }

    public static String line(String requestId, String method, String path, int status, long millis) {
        return "[" + requestId + "] " + method + " " + path + " -> " + (status == 0 ? "no status" : status)
                + " (" + millis + " ms)";
    }
}
