package com.codecraft.lesson.repository;

import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    @Query("""
        SELECT l FROM Lesson l
        WHERE (:topic IS NULL OR LOWER(l.topic) = LOWER(:topic))
          AND (:difficulty IS NULL OR l.difficulty = :difficulty)
          AND (:q IS NULL OR LOWER(l.title) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(l.topic) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(l.theory) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY l.id ASC
    """)
    List<Lesson> search(@Param("topic") String topic,
                        @Param("difficulty") Difficulty difficulty,
                        @Param("q") String q);

    @Query("SELECT DISTINCT l.topic FROM Lesson l")
    List<String> findDistinctTopics();
}