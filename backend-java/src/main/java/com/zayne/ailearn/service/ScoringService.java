package com.zayne.ailearn.service;

import com.zayne.ailearn.dto.quiz.AnswerRecordDto;
import com.zayne.ailearn.dto.quiz.Question;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 评分服务，计算正确率。
 */
@Service
public class ScoringService {

    /** 计算本次闯关的得分摘要 */
    public ScoreSummary score(List<Question> questions, List<AnswerRecordDto> records) {
        int total = questions == null ? 0 : questions.size();
        int correct = 0;
        if (records != null) {
            for (AnswerRecordDto r : records) {
                if (Boolean.TRUE.equals(r.isCorrect())) {
                    correct++;
                }
            }
        }
        int accuracy = total == 0 ? 0 : (int) Math.round(correct * 100.0 / total);
        return new ScoreSummary(total, correct, accuracy);
    }

    /** 得分摘要：总题数、答对数、正确率（0-100 整数） */
    public record ScoreSummary(int totalQuestions, int correctCount, int accuracy) {}
}
