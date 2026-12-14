package com.codecraft.grading.service;

import com.codecraft.grading.client.LessonClient;
import com.codecraft.grading.dto.LessonStat;
import com.codecraft.grading.dto.SubmissionRequest;
import com.codecraft.grading.dto.SubmissionResult;
import com.codecraft.grading.dto.SubmissionSummary;
import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.exception.BadRequestException;
import com.codecraft.grading.exception.NotFoundException;
import com.codecraft.grading.grading.GradeReport;
import com.codecraft.grading.grading.Grader;
import com.codecraft.grading.model.CheckRecord;
import com.codecraft.grading.model.Submission;
import com.codecraft.grading.model.Texts;
import com.codecraft.grading.model.Verdict;
import com.codecraft.grading.repository.SubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class SubmissionService {

    private static final Pattern STUDENT_ID = Pattern.compile("[A-Za-z0-9._@-]{2,40}");

    private final SubmissionRepository repository;
    private final LessonClient lessons;
    private final Grader grader;

    public SubmissionService(SubmissionRepository repository, LessonClient lessons, Grader grader) {
        this.repository = repository;
        this.lessons = lessons;
        this.grader = grader;
    }

    public SubmissionResult submit(SubmissionRequest request) {
        String studentId = normaliseStudentId(request.studentId());
        GradingSpec spec = lessons.fetchGradingSpec(request.lessonId());
        GradeReport report = grader.grade(spec, request.sourceCode());

        List<CheckRecord> records = report.checks().stream().map(CheckRecord::from).toList();
        Submission submission = new Submission(studentId, request.lessonId(), Texts.cut(spec.title(), 120),
                request.sourceCode(), report.verdict(), report.score(), report.passedChecks(), report.totalChecks(),
                Texts.cut(report.compileOutput(), 10000), report.runner(), records);
        Submission saved = repository.save(submission);
        return SubmissionResult.from(saved, report.checks());
    }

    @Transactional(readOnly = true)
    public List<SubmissionSummary> history(String studentId, Long lessonId) {
        String id = normaliseStudentId(studentId);
        List<Submission> found = lessonId == null
                ? repository.findByStudentIdOrderByIdDesc(id)
                : repository.findByStudentIdAndLessonIdOrderByIdDesc(id, lessonId);
        return found.stream().map(SubmissionSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public SubmissionResult get(Long id) {
        return repository.findById(id)
                .map(SubmissionResult::from)
                .orElseThrow(() -> new NotFoundException("Submission " + id + " was not found."));
    }

    @Transactional(readOnly = true)
    public List<LessonStat> stats() {
        Map<Long, List<Submission>> byLesson = repository.findAll().stream()
                .collect(Collectors.groupingBy(Submission::getLessonId, TreeMap::new, Collectors.toList()));
        List<LessonStat> stats = new ArrayList<>();
        byLesson.forEach((lessonId, submissions) -> {
            long students = submissions.stream().map(Submission::getStudentId).distinct().count();
            long passed = submissions.stream()
                    .filter(submission -> submission.getVerdict() == Verdict.PASSED)
                    .map(Submission::getStudentId)
                    .distinct()
                    .count();
            String title = submissions.stream()
                    .max(Comparator.comparing(Submission::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                    .map(Submission::getLessonTitle)
                    .orElse("Lesson " + lessonId);
            int passRate = students == 0 ? 0 : (int) Math.round(100.0 * passed / students);
            stats.add(new LessonStat(lessonId, title, submissions.size(), students, passed, passRate));
        });
        return stats;
    }

    static String normaliseStudentId(String studentId) {
        String id = studentId == null ? "" : studentId.trim();
        if (!STUDENT_ID.matcher(id).matches()) {
            throw new BadRequestException("Student ID: 2 to 40 letters, digits or . _ @ -");
        }
        return id.toLowerCase(Locale.ROOT);
    }
}
