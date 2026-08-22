package com.zayne.ailearn.domain;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * 题库会话，对应 quiz_sessions 表。
 * questions_json 存结构化题目 JSON。
 */
@Data
@Entity
@Table(name = "quiz_sessions")
public class QuizSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quiz_id", nullable = false, unique = true)
    private String quizId;

    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private String title;

    private String summary;

    @Column(name = "user_input")
    private String userInput;

    /** JSONB 字段，以字符串形式存储题目 JSON */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "questions_json", nullable = false, columnDefinition = "jsonb")
    private String questionsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }
}
