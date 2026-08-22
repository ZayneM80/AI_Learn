package com.zayne.ailearn.dto.user;

/** 更新用户资料请求，字段均可空（只更新传入的字段） */
public record UpdateProfileRequest(
        String nickname,
        String avatarUrl
) {}
