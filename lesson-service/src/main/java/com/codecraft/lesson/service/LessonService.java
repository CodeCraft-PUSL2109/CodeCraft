package com.codecraft.lesson.service;

import com.codecraft.lesson.dto.GradingSpec;
import com.codecraft.lesson.dto.LessonDetail;
import com.codecraft.lesson.dto.LessonRequest;
import com.codecraft.lesson.dto.LessonSummary;
import com.codecraft.lesson.dto.LessonView;
import com.codecraft.lesson.exception.BadRequestException;
import com.codecraft.lesson.exception.NotFoundException;
import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.Lesson;
import com.codecraft.lesson.model.StructureRule;
import com.codecraft.lesson.model.TestCase;
import com.codecraft.lesson.repository.LessonRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Service
public class LessonService {

    private final LessonRepository repository;

    public LessonService(LessonRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<LessonSummary> search(String topic, Difficulty difficulty, String text) {
        String wantedTopic = clean(topic);
        String needle = clean(text).toLowerCase(Locale.ROOT);
        return repository.findAll(Sort.by("id")).stream()
                .filter(lesson -> wantedTopic.isEmpty() || lesson.getTopic().equalsIgnoreCase(wantedTopic))
                .filter(lesson -> difficulty == null || lesson.getDifficulty() == difficulty)
                .filter(lesson -> needle.isEmpty() || containsText(lesson, needle))
                .map(LessonSummary::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> topics() {
        return repository.findAll().stream()
                .map(Lesson::getTopic)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    @Transactional(readOnly = true)
    public LessonView getView(Long id) {
        return LessonView.from(find(id));
    }

    @Transactional(readOnly = true)
    public LessonDetail getDetail(Long id) {
        return LessonDetail.from(find(id));
    }

    @Transactional(readOnly = true)
    public GradingSpec getGradingSpec(Long id) {
        return GradingSpec.from(find(id));
    }

    @Transactional
    public LessonDetail create(LessonRequest request) {
        checkRules(request);
        Lesson lesson = new Lesson(request.title().trim(), request.topic().trim(), request.difficulty(),
                request.theory(), request.starterCode(), request.outputMatch());
        lesson.replaceTestCases(toTestCases(request));
        lesson.replaceStructureRules(toRules(request));
        return LessonDetail.from(repository.save(lesson));
    }

    @Transactional
    public LessonDetail update(Long id, LessonRequest request) {
        checkRules(request);
        Lesson lesson = find(id);
        lesson.update(request.title().trim(), request.topic().trim(), request.difficulty(),
                request.theory(), request.starterCode(), request.outputMatch());
        lesson.replaceTestCases(toTestCases(request));
        lesson.replaceStructureRules(toRules(request));
        return LessonDetail.from(repository.saveAndFlush(lesson));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Lesson find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Lesson " + id + " was not found."));
    }

    static void checkRules(LessonRequest request) {
        boolean hasVisibleTest = request.testCases().stream().anyMatch(test -> !test.hidden());
        if (!hasVisibleTest) {
            throw new BadRequestException("Add at least one visible test case: students see it as an example.");
        }
        if (!request.starterCode().contains("class Main")) {
            throw new BadRequestException(
                    "The starter code must contain a class called Main (public class Main { ... }), like Judge0 expects.");
        }
        List<LessonRequest.StructureRuleRequest> rules = rulesOf(request);
        for (int i = 0; i < rules.size(); i++) {
            try {
                Pattern.compile(rules.get(i).pattern());
            } catch (PatternSyntaxException e) {
                throw new BadRequestException("Structure rule " + (i + 1) + ": the pattern is not a valid regular expression ("
                        + e.getDescription() + ").");
            }
        }
    }

    private static List<TestCase> toTestCases(LessonRequest request) {
        return request.testCases().stream()
                .map(test -> new TestCase(test.input(), test.expectedOutput(), test.hidden()))
                .toList();
    }

    private static List<StructureRule> toRules(LessonRequest request) {
        return rulesOf(request).stream()
                .map(rule -> new StructureRule(rule.kind(), rule.pattern().trim(), rule.message().trim()))
                .toList();
    }

    private static List<LessonRequest.StructureRuleRequest> rulesOf(LessonRequest request) {
        return request.structureRules() == null ? List.of() : request.structureRules();
    }

    private static boolean containsText(Lesson lesson, String lowerCaseNeedle) {
        return lesson.getTitle().toLowerCase(Locale.ROOT).contains(lowerCaseNeedle)
                || lesson.getTopic().toLowerCase(Locale.ROOT).contains(lowerCaseNeedle)
                || lesson.getTheory().toLowerCase(Locale.ROOT).contains(lowerCaseNeedle);
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
