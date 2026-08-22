package com.zayne.ailearn.llm;

import com.zayne.ailearn.dto.quiz.QuestionOption;

import java.util.List;

/**
 * 出题时大模型输出的单题结构。
 * LangChain4j {@code with_structured_output} 等价：模型 JSON 输出自动映射到本 record。
 */
public record QuizQuestion(

        String id,
        String type,
        String stem,
        List<QuestionOption> options,
        List<String> answer,
        String explanation,
        String knowledgePoint,
        String difficulty
) {}
