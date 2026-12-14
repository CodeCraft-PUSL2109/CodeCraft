package com.codecraft.lesson.dto;

import com.codecraft.lesson.dto.LessonRequest.StructureRuleDto;
import com.codecraft.lesson.dto.LessonRequest.TestCaseDto;
import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.OutputMatchMode;
import java.time.Instant;
import java.util.List;

public record LessonDetail(
        Long id,
        String title,
        String topic,
        Difficulty difficulty,
        String theory,
        String starterCode,
        OutputMatchMode outputMatch,
        List<TestCaseDto> testCases,
        List<StructureRuleDto> structureRules,
        Instant createdAt,
        Instant updatedAt
) {}