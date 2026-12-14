package com.codecraft.grading.service;

import com.codecraft.grading.client.IdeClient;
import com.codecraft.grading.client.LessonClient;
import com.codecraft.grading.dto.LessonStat;
import com.codecraft.grading.dto.SubmissionRequest;
import com.codecraft.grading.dto.SubmissionResult;
import com.codecraft.grading.dto.remote.ExecutionResponse;
import com.codecraft.grading.dto.remote.ExecutionResponse.RunResult;
import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.dto.remote.GradingSpec.OutputMatchMode;
import com.codecraft.grading.dto.remote.GradingSpec.TestCaseSpec;
import com.codecraft.grading.exception.BadRequestException;
import com.codecraft.grading.exception.NotFoundException;
import com.codecraft.grading.exception.ServiceUnavailableException;
import com.codecraft.grading.grading.CodeStructureStrategy;
import com.codecraft.grading.grading.Grader;
import com.codecraft.grading.grading.OutputMatchStrategy;
import com.codecraft.grading.model.Submission;
import com.codecraft.grading.model.Verdict;
import com.codecraft.grading.repository.SubmissionRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SubmissionServiceTest {

    private static final GradingSpec ADD = new GradingSpec(2L, "Add two numbers", OutputMatchMode.EXACT,
            List.of(new TestCaseSpec("3 4", "7", false), new TestCaseSpec("-5 -6", "-11", true)), List.of());

    private final SubmissionRepository repository = mock(SubmissionRepository.class);

    private static final IdeClient CORRECT_PROGRAM = (code, inputs) -> new ExecutionResponse("java", "local", true, null,
            List.of(new RunResult(0, "OK", "7\n", "", 0, 5, null), new RunResult(1, "OK", "-11\n", "", 0, 5, null)));

    private SubmissionService service(LessonClient lessons, IdeClient ide) {
        Grader grader = new Grader(List.of(new OutputMatchStrategy(), new CodeStructureStrategy()), ide);
        return new SubmissionService(repository, lessons, grader);
    }

    @Test
    void aGradedSubmissionIsSavedWithALowerCaseStudentId() {
        when(repository.save(any(Submission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        SubmissionService service = service(id -> ADD, CORRECT_PROGRAM);

        SubmissionResult result = service.submit(new SubmissionRequest(" Kasun.P ", 2L, "class Main {}"));

        assertEquals(Verdict.PASSED, result.verdict());
        assertEquals(100, result.score());
        assertEquals("kasun.p", result.studentId());
        assertEquals("Add two numbers", result.lessonTitle());
        verify(repository).save(any(Submission.class));
    }

    @Test
    void anUnknownLessonIsA404AndNothingIsSaved() {
        SubmissionService service = service(id -> {
            throw new NotFoundException("Lesson " + id + " was not found.");
        }, CORRECT_PROGRAM);

        assertThrows(NotFoundException.class, () -> service.submit(new SubmissionRequest("kasun", 99L, "class Main {}")));
        verify(repository, never()).save(any(Submission.class));
    }

    @Test
    void whenTheIdeServiceIsDownNothingIsSaved() {
        SubmissionService service = service(id -> ADD, (code, inputs) -> {
            throw new ServiceUnavailableException("The IDE service is not available right now. Please try again.");
        });

        assertThrows(ServiceUnavailableException.class, () -> service.submit(new SubmissionRequest("kasun", 2L, "class Main {}")));
        verify(repository, never()).save(any(Submission.class));
    }

    @Test
    void historyRefusesAStrangeStudentId() {
        SubmissionService service = service(id -> ADD, CORRECT_PROGRAM);

        assertThrows(BadRequestException.class, () -> service.history("<script>", null));
    }

    @Test
    void statsCountAttemptsStudentsAndPassRatePerLesson() {
        when(repository.findAll()).thenReturn(List.of(
                submission("kasun", 2L, Verdict.FAILED),
                submission("kasun", 2L, Verdict.PASSED),
                submission("nimali", 2L, Verdict.COMPILE_ERROR),
                submission("nimali", 1L, Verdict.PASSED)));
        SubmissionService service = service(id -> ADD, CORRECT_PROGRAM);

        List<LessonStat> stats = service.stats();

        assertEquals(2, stats.size());
        assertEquals(1L, stats.get(0).lessonId());
        assertEquals(100, stats.get(0).passRate());
        LessonStat add = stats.get(1);
        assertEquals(3, add.attempts());
        assertEquals(2, add.students());
        assertEquals(1, add.studentsPassed());
        assertEquals(50, add.passRate());
    }

    private static Submission submission(String student, Long lessonId, Verdict verdict) {
        return new Submission(student, lessonId, "Lesson " + lessonId, "class Main {}", verdict,
                verdict == Verdict.PASSED ? 100 : 0, 0, 2, null, "local", List.of());
    }
}
