package com.zayne.ailearn.common.exception;

/** 报告生成失败（500 / code 5002）。 */
public class ReportGenerationException extends BusinessException {

    public ReportGenerationException(String message) {
        super(5002, 500, message);
    }
}
