package com.zayne.ailearn.repository;

import com.zayne.ailearn.domain.QuizSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizSessionRepository extends JpaRepository<QuizSession, Long> {

    /**
     * ⚠️ 仅限内部异步任务/报表工具使用。
     * 对外接口必须用 findByQuizIdAndUserId（多用户隔离，RLS 也会兜底，只是这里加签名防止忘了传）。
     */
    Optional<QuizSession> findByQuizId(String quizId);

    /** 安全查询：确认 quizId 的 owner 是 userId 才返回（对外接口都用这个）。 */
    Optional<QuizSession> findByQuizIdAndUserId(String quizId, Long userId);

    Page<QuizSession> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    long countByUserId(Long userId);
}
