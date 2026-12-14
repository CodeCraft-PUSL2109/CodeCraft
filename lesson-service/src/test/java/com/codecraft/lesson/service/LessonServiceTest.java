package com.codecraft.lesson.service;

import com.codecraft.lesson.config.DemoDataLoader;
import com.codecraft.lesson.dto.GradingSpec;
import com.codecraft.lesson.dto.LessonDetail;
import com.codecraft.lesson.dto.LessonRequest;
import com.codecraft.lesson.dto.LessonRequest.StructureRuleRequest;
import com.codecraft.lesson.dto.LessonRequest.TestCaseRequest;
import com.codecraft.lesson.dto.LessonSummary;
import com.codecraft.lesson.dto.LessonView;
import com.codecraft.lesson.exception.BadRequestException;
import com.codecraft.lesson.exception.NotFoundException;
import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.Lesson;
import com.codecraft.lesson.model.OutputMatchMode;
import com.codecraft.lesson.model.RuleKind;
import com.codecraft.lesson.model.StructureRule;
import com.codecraft.lesson.model.TestCase;
import com.codecraft.lesson.repository.LessonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LessonServiceTest {

    private static final String STARTER = "public class Main {\n    public static void main(String[] args) {\n    }\n}\n";

    private final LessonRepository repository = mock(LessonRepository.class);
    private final LessonService service = new LessonService(repository);

    private static TestCaseRequest visible(String input, String expected) {
        return new TestCaseRequest(input, expected, false);
    }

    private static TestCaseRequest hiddenTest(String input, String expected) {
        return new TestCaseRequest(input, expected, true);
    }

    private static LessonRequest request(String starterCode, List<TestCaseRequest> tests, List<StructureRuleRequest> rules) {
        return new LessonRequest("Doubling", "Basics", Difficulty.BEGINNER, "Read n, print 2n.", starterCode,
                OutputMatchMode.EXACT, tests, rules);
    }

    private static Lesson lesson(String title, String topic, Difficulty difficulty, String theory) {
        Lesson lesson = new Lesson(title, topic, difficulty, theory, STARTER, OutputMatchMode.EXACT);
        lesson.replaceTestCases(List.of(new TestCase("2", "4", false), new TestCase("5", "10", true)));
        lesson.replaceStructureRules(List.of(new StructureRule(RuleKind.REQUIRED, "\\*", "Multiply")));
        return lesson;
    }

    @Test
    void createRejectsALessonWithoutAVisibleTest() {
        LessonRequest request = request(STARTER, List.of(hiddenTest("2", "4")), List.of());

        BadRequestException error = assertThrows(BadRequestException.class, () -> service.create(request));
        assertTrue(error.getMessage().contains("visible"));
        verify(repository, never()).save(any(Lesson.class));
    }

    @Test
    void createRejectsStarterCodeWithoutClassMain() {
        LessonRequest request = request("public class Program { }", List.of(visible("2", "4")), List.of());

        BadRequestException error = assertThrows(BadRequestException.class, () -> service.create(request));
        assertTrue(error.getMessage().contains("Main"));
    }

    @Test
    void createRejectsARuleWhosePatternIsNotARegularExpression() {
        LessonRequest request = request(STARTER, List.of(visible("2", "4")),
                List.of(new StructureRuleRequest(RuleKind.REQUIRED, "for (", "Use a loop")));

        BadRequestException error = assertThrows(BadRequestException.class, () -> service.create(request));
        assertTrue(error.getMessage().startsWith("Structure rule 1"));
    }

    @Test
    void createSavesTheLessonWithItsTestsAndRules() {
        when(repository.save(any(Lesson.class))).thenAnswer(invocation -> invocation.getArgument(0));
        LessonRequest request = request(STARTER, List.of(visible("2", "4"), hiddenTest("5", "10")),
                List.of(new StructureRuleRequest(RuleKind.FORBIDDEN, "Math\\.", "  No Math class  ")));

        LessonDetail created = service.create(request);

        assertEquals("Doubling", created.title());
        assertEquals(2, created.testCases().size());
        assertTrue(created.testCases().get(1).hidden());
        assertEquals("No Math class", created.structureRules().get(0).message());
    }

    @Test
    void aMissingRuleListCountsAsNoRules() {
        when(repository.save(any(Lesson.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LessonDetail created = service.create(request(STARTER, List.of(visible("2", "4")), null));

        assertTrue(created.structureRules().isEmpty());
    }

    @Test
    void studentsSeeExamplesButNeverHiddenTestsOrRulePatterns() {
        when(repository.findById(1L)).thenReturn(Optional.of(lesson("Doubling", "Basics", Difficulty.BEGINNER, "x")));

        LessonView view = service.getView(1L);

        assertEquals(1, view.examples().size());
        assertEquals("4", view.examples().get(0).expectedOutput());
        assertEquals(1, view.hiddenTestCount());
        assertEquals(List.of("Multiply"), view.requirements());
    }

    @Test
    void theGradingSpecContainsHiddenTestsToo() {
        when(repository.findById(1L)).thenReturn(Optional.of(lesson("Doubling", "Basics", Difficulty.BEGINNER, "x")));

        GradingSpec spec = service.getGradingSpec(1L);

        assertEquals(2, spec.testCases().size());
        assertTrue(spec.testCases().get(1).hidden());
        assertEquals("\\*", spec.structureRules().get(0).pattern());
    }

    @Test
    void anUnknownLessonIsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getView(99L));
        assertThrows(NotFoundException.class, () -> service.delete(99L));
    }

    @Test
    void searchFiltersByTopicDifficultyAndText() {
        when(repository.findAll(any(Sort.class))).thenReturn(List.of(
                lesson("Hello", "Basics", Difficulty.BEGINNER, "printing"),
                lesson("Loops", "Loops", Difficulty.BEGINNER, "for and while"),
                lesson("Arrays", "Arrays", Difficulty.INTERMEDIATE, "an int array")));

        assertEquals(3, service.search(null, null, null).size());
        assertEquals(List.of("Loops"), titles(service.search("loops", null, null)));
        assertEquals(List.of("Arrays"), titles(service.search(null, Difficulty.INTERMEDIATE, "  ")));
        assertEquals(List.of("Loops"), titles(service.search(null, null, "WHILE")));
        assertTrue(service.search("Basics", Difficulty.INTERMEDIATE, null).isEmpty());
    }

    private static List<String> titles(List<LessonSummary> lessons) {
        return lessons.stream().map(LessonSummary::title).toList();
    }

    @Test
    void everyDemoLessonPassesTheServiceRules() throws Exception {
        List<Lesson> saved = new ArrayList<>();
        LessonRepository fake = mock(LessonRepository.class);
        when(fake.count()).thenReturn(0L);
        when(fake.saveAll(any())).thenAnswer(invocation -> {
            Iterable<Lesson> lessons = invocation.getArgument(0);
            lessons.forEach(saved::add);
            return saved;
        });

        new DemoDataLoader(fake).run();

        assertEquals(6, saved.size());
        for (Lesson lesson : saved) {
            LessonRequest asRequest = new LessonRequest(lesson.getTitle(), lesson.getTopic(), lesson.getDifficulty(),
                    lesson.getTheory(), lesson.getStarterCode(), lesson.getOutputMatch(),
                    lesson.getTestCases().stream().map(t -> new TestCaseRequest(t.getInput(), t.getExpectedOutput(), t.isHidden())).toList(),
                    lesson.getStructureRules().stream().map(r -> new StructureRuleRequest(r.getKind(), r.getPattern(), r.getMessage())).toList());
            LessonService.checkRules(asRequest);
            assertFalse(lesson.getTheory().isBlank(), lesson.getTitle());
        }
    }

    @Test
    void demoLessonsAreOnlyAddedToAnEmptyDatabase() throws Exception {
        LessonRepository fake = mock(LessonRepository.class);
        when(fake.count()).thenReturn(3L);

        new DemoDataLoader(fake).run();

        verify(fake, never()).saveAll(any());
    }
}
