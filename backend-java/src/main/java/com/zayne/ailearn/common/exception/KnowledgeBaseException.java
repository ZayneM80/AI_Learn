package com.zayne.ailearn.common.exception;

/** 知识库错误（400 / code 4001）。 */
public class KnowledgeBaseException extends BusinessException {

    public KnowledgeBaseException(String message) {
        super(4001, 400, message);
    }
}
