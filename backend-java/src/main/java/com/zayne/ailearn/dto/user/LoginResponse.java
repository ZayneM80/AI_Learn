package com.zayne.ailearn.dto.user;

/** 登录响应：token + 用户简要 */
public record LoginResponse(
        String token,
        UserBrief user
) {}
