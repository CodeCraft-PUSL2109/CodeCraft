package com.codecraft.lesson.security;

import com.codecraft.lesson.exception.UnauthorizedException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class TutorKeyCheck {

    public static final String HEADER = "X-Tutor-Key";

    private final byte[] expectedKey;

    public TutorKeyCheck(LessonProperties properties) {
        String key = properties.tutorKey() == null ? "" : properties.tutorKey().trim();
        this.expectedKey = key.getBytes(StandardCharsets.UTF_8);
    }

    public void require(String providedKey) {
        if (expectedKey.length == 0) {
            throw new UnauthorizedException("Editing lessons is switched off. Set TUTOR_KEY and restart lesson-service.");
        }
        byte[] provided = providedKey == null ? new byte[0] : providedKey.trim().getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedKey, provided)) {
            throw new UnauthorizedException("This needs the tutor key. Enter it on the Tutor page.");
        }
    }
}
