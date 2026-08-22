package com.zayne.ailearn.llm;

import java.util.List;

/** 出题结构化输出。 */
public record QuizOutput(
        String title,
        String summary,
        List<QuizQuestion> questions
) {}
