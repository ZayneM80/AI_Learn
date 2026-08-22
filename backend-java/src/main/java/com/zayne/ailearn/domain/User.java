package com.zayne.ailearn.domain;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

/**
 * 用户实体，对应 users 表。
 *
 * <p>openid 可空（预留微信登录），含 username/password（账号密码登录）。
 */
@Data
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String openid;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String nickname = "学习者";

    @Column(name = "avatar_url", nullable = false)
    private String avatarUrl = "";

    @Column(name = "total_xp", nullable = false)
    private Integer totalXp = 0;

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
