package com.codecraft.lesson.security;

import com.codecraft.lesson.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TutorKeyCheckTest {

    @Test
    void theRightKeyIsAccepted() {
        TutorKeyCheck check = new TutorKeyCheck(new LessonProperties("s3cret"));

        assertDoesNotThrow(() -> check.require("s3cret"));
        assertDoesNotThrow(() -> check.require("  s3cret "));
    }

    @Test
    void aMissingOrWrongKeyIsRefused() {
        TutorKeyCheck check = new TutorKeyCheck(new LessonProperties("s3cret"));

        assertThrows(UnauthorizedException.class, () -> check.require(null));
        assertThrows(UnauthorizedException.class, () -> check.require("S3CRET"));
        assertThrows(UnauthorizedException.class, () -> check.require("s3cret!"));
    }

    @Test
    void anEmptyConfiguredKeySwitchesEditingOff() {
        TutorKeyCheck check = new TutorKeyCheck(new LessonProperties(" "));

        UnauthorizedException error = assertThrows(UnauthorizedException.class, () -> check.require(""));
        assertTrue(error.getMessage().contains("TUTOR_KEY"));
    }
}
