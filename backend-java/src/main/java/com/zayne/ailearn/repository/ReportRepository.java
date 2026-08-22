package com.zayne.ailearn.repository;

import com.zayne.ailearn.domain.Report;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {

    /**
     * ⚠️ 仅限内部工具使用。对外接口必须用 findByQuizIdAndUserId。
     */
    Optional<Report> findByQuizId(String quizId);

    /** 安全查询：确认 quizId 的 owner 是 userId 才返回（对外接口都用这个）。 */
    Optional<Report> findByQuizIdAndUserId(String quizId, Long userId);
}
