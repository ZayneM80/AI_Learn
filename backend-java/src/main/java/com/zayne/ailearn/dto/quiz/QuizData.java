package com.zayne.ailearn.dto.quiz;

import java.util.List;

/** 题库数据，序列化为：quiz_id/title/summary/questions */
public record QuizData(
        String quizId,
        String title,
        String summary,
        List<Question> questions
) {}
