package com.zayne.ailearn.dto.user;

import jakarta.validation.constraints.NotBlank;

/** 登录请求（账号密码） */
public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password
) {}
