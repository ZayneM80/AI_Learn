package com.zayne.ailearn.domain;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

/** 知识库文档，对应 kb_documents 表。状态：processing→ready/failed。 */
@Data
@Entity
@Table(name = "kb_documents")
public class KbDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "doc_id", nullable = false, unique = true)
    private String docId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "file_type", nullable = false)
    private String fileType;

    @Column(name = "file_size", nullable = false)
    private Integer fileSize;

    /** processing / ready / failed */
    @Column(nullable = false)
    private String status = "processing";

    @Column(name = "chunk_count", nullable = false)
    private Integer chunkCount = 0;

    /** 磁盘相对 data 根目录的真实路径，例如 users/1/kb/doc_abc/original.pdf */
    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath = "";

    /** 原始文件字节数（前端显示大小 & 用户配额 & 清理日志统计） */
    @Column(name = "storage_size_bytes", nullable = false)
    private Long storageSizeBytes = 0L;

    /** 原始文件 SHA-256（小写 hex 64 位），同一个用户重复传同一个文件 → 秒传复用 storagePath */
    @Column(name = "original_sha256", length = 64, nullable = false)
    private String originalSha256 = "";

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
