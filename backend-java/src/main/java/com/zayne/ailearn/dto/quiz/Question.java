package com.zayne.ailearn.dto.quiz;

import java.util.List;

/**
 * 题目。
 * 字段经全局 snake_case 序列化为：id/type/stem/options/answer/explanation/knowledge_point/difficulty
 */
public record Question(
        String id,
        String type,
        String stem,
        List<QuestionOption> options,
        List<String> answer,
        String explanation,
        String knowledgePoint,
        String difficulty
) {}
