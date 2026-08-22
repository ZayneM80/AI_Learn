package com.zayne.ailearn.dto.user;

/** 用户简要信息（登录返回 + 缓存） */
public record UserBrief(
        Long id,
        String nickname,
        String avatarUrl,
        Integer totalXp
) {}
