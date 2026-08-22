package com.zayne.ailearn.repository;

import com.zayne.ailearn.domain.AnswerRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AnswerRecordRepository extends JpaRepository<AnswerRecord, Long> {

    /**
     * ⚠️ 仅限内部工具使用。对外接口必须用 findByQuizIdAndUserId。
     */
    Optional<AnswerRecord> findByQuizId(String quizId);

    /** 安全查询：确认 quizId 的 owner 是 userId 才返回（对外接口都用这个）。 */
    Optional<AnswerRecord> findByQuizIdAndUserId(String quizId, Long userId);

    /**
     * 用户答题统计：总题数、答对数。
     * （平均正确率口径已经改成「全局正确率」= SUM(correct) / SUM(total) × 100，见 UserService.calculateAndRefreshStats。
     *  这里 AVG(a.accuracy) 只是聚合返回一个冗余字段，真正对外显示的口径在 Service 层用 correctCount/totalQuestions 算。
     *  无记录时 COALESCE 保证返回 0，避免 null。
     */
    @Query("""
            SELECT COALESCE(SUM(a.totalQuestions), 0) AS totalQuestions,
                   COALESCE(SUM(a.correctCount), 0) AS correctCount,
                   COALESCE(AVG(a.accuracy), 0) AS avgAccuracy
            FROM AnswerRecord a WHERE a.userId = :userId
            """)
    UserAnswerStats aggregateUserStats(@Param("userId") Long userId);

    /** 投影接口，承载聚合统计结果 */
    interface UserAnswerStats {
        Long getTotalQuestions();
        Long getCorrectCount();
        Double getAvgAccuracy();
    }
}
