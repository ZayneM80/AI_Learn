package com.zayne.ailearn.repository;

import com.zayne.ailearn.domain.QuizTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizTaskRepository extends JpaRepository<QuizTask, Long> {

    /** ⚠️ 仅限内部异步任务使用。对外接口用 findByTaskIdAndUserId。 */
    Optional<QuizTask> findByTaskId(String taskId);

    /** 安全查询：对外轮询接口都用这个，先确认 owner 匹配再返回。 */
    Optional<QuizTask> findByTaskIdAndUserId(String taskId, Long userId);
}
