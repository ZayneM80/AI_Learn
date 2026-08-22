package com.zayne.ailearn.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import com.zayne.ailearn.common.ApiResponse;

/**
 * 全局异常处理。
 *
 * <p>统一返回 {@code {code, message, data}} 结构，确保前端始终能拿到可读的 message。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常：按自身携带的 code/httpStatus 返回 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Object>> handleBusiness(BusinessException ex) {
        log.warn("business_exception code={} msg={}", ex.getCode(), ex.getMessage());
        return ResponseEntity.status(ex.getHttpStatus())
                .body(ApiResponse.error(ex.getCode(), ex.getMessage()));
    }

    /** 参数校验失败：400 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .orElse("参数校验失败");
        log.warn("validation_failed msg={}", msg);
        return ResponseEntity.status(400).body(ApiResponse.error(400, msg));
    }

    /** 请求体 JSON 格式错误 / 缺少 body：400 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleNotReadable(HttpMessageNotReadableException ex) {
        log.warn("message_not_readable {}", ex.getMessage());
        return ResponseEntity.status(400).body(ApiResponse.error(400, "请求体格式错误或为空"));
    }

    /** 缺少必填查询参数：400 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingParam(MissingServletRequestParameterException ex) {
        String msg = "缺少必填参数: " + ex.getParameterName();
        log.warn("missing_param {}", ex.getParameterName());
        return ResponseEntity.status(400).body(ApiResponse.error(400, msg));
    }

    /** 请求方法不支持：405 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        String msg = "请求方法不支持: " + ex.getMethod();
        log.warn("method_not_supported {}", ex.getMethod());
        return ResponseEntity.status(405).body(ApiResponse.error(405, msg));
    }

    /** 接口不存在：404 */
    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNotFound(NoHandlerFoundException ex) {
        log.warn("no_handler {}", ex.getRequestURL());
        return ResponseEntity.status(404).body(ApiResponse.error(404, "接口不存在"));
    }

    /** 上传文件超限：413 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Object>> handleUploadExceeded(MaxUploadSizeExceededException ex) {
        log.warn("upload_exceeded {}", ex.getMessage());
        return ResponseEntity.status(413).body(ApiResponse.error(413, "上传文件过大"));
    }

    /** 非法参数：400 */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Object>> handleIllegalArg(IllegalArgumentException ex) {
        log.warn("illegal_argument {}", ex.getMessage());
        return ResponseEntity.status(400).body(ApiResponse.error(400, ex.getMessage() != null ? ex.getMessage() : "参数错误"));
    }

    /** 兜底：500 / code 5000 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleUnhandled(Exception ex) {
        log.error("unhandled_exception", ex);
        String msg = ex.getMessage();
        if (msg == null || msg.isBlank()) {
            msg = "服务器内部错误，请稍后重试";
        }
        return ResponseEntity.status(500).body(ApiResponse.error(5000, msg));
    }
}
