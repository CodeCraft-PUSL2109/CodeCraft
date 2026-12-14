package com.codecraft.lesson.dto;

import com.codecraft.lesson.dto.LessonRequest.StructureRuleDto;
import com.codecraft.lesson.dto.LessonRequest.TestCaseDto;
import com.codecraft.lesson.model.OutputMatchMode;
import java.util.List;

public record GradingSpec(
        Long lessonId,
        String title,
        String topic,
        OutputMatchMode outputMatch,
        List<TestCaseDto> testCases,
        List<StructureRuleDto> structureRules
) {}