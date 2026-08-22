package com.zayne.ailearn.dto.user;

/** 用户资料（含统计聚合） */
public record UserProfile(
        Long id,
        String nickname,
        String avatarUrl,
        Integer totalXp,
        Integer quizCount,
        Integer correctCount,
        Double averageAccuracy
) {}
