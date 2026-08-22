package com.zayne.ailearn.domain;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * 异步出题任务，对应 quiz_tasks 表。状态机：pending→running→completed/failed。
 */
@Data
@Entity
@Table(name = "quiz_tasks")
public class QuizTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false, unique = true)
    private String taskId;

    @Column(name = "user_id")
    private Long userId;

    /** pending / running / completed / failed */
    @Column(nullable = false)
    private String status = "pending";

    @Column(name = "user_input", nullable = false)
    private String userInput;

    @Column(name = "question_count", nullable = false)
    private Integer questionCount = 5;

    @Column(nullable = false)
    private String difficulty = "mixed";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "result_json", columnDefinition = "jsonb")
    private String resultJson;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }
}
