package com.codecraft.grading.repository;

import com.codecraft.grading.model.Submission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    List<Submission> findByStudentIdOrderByIdDesc(String studentId);

    List<Submission> findByStudentIdAndLessonIdOrderByIdDesc(String studentId, Long lessonId);
}
