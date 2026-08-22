package com.zayne.ailearn.common.exception;

/** 内容安全过滤失败（400 / code 4000）。 */
public class ContentFilterException extends BusinessException {

    public ContentFilterException(String message) {
        super(4000, 400, message);
    }
}
