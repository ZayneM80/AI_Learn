package com.zayne.ailearn.common;

/**
 * 统一响应结构 {@code {code, message, data}}。
 *
 * <p>错误码定义：
 * <ul>
 *   <li>0 成功</li>
 *   <li>4000 内容过滤失败</li>
 *   <li>4001 知识库错误 / 鉴权失败</li>
 *   <li>4010 登录失效</li>
 *   <li>5000 兜底内部错误</li>
 *   <li>5001 出题失败</li>
 *   <li>5002 报告生成失败</li>
 * </ul>
 */
public record ApiResponse<T>(int code, String message, T data) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(0, "ok", data);
    }

    public static <T> ApiResponse<T> success() {
        return new ApiResponse<>(0, "ok", null);
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}
