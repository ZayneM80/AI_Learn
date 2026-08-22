package com.zayne.ailearn.common.exception;

/** 鉴权失败（401 / code 4010）。 */
public class AuthenticationException extends BusinessException {

    public AuthenticationException(String message) {
        super(4010, 401, message);
    }

    public AuthenticationException() {
        this("未登录或登录已过期");
    }

    /** 用户名或密码错误（400 / code 4002） */
    public static AuthenticationException badCredentials() {
        return new AuthenticationException(4002, 400, "用户名或密码错误");
    }

    private AuthenticationException(int code, int httpStatus, String message) {
        super(code, httpStatus, message);
    }
}
