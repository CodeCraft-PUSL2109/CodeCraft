package com.codecraft.grading.exception;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        Instant timestamp,
        int status,
        String error,                       // the standard name of the status, e.g. "Not Found"
        String message,                     // a sentence a person can read
        String path,                        // which URL was called
        Map<String, String> fieldErrors) {  // field name -> problem; only filled for validation errors
}
