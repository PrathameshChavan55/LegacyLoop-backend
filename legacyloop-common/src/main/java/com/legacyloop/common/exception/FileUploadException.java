package com.legacyloop.common.exception;

public class FileUploadException extends BusinessException {

    public FileUploadException(ErrorCode errorCode) {
        super(errorCode);
    }

    public FileUploadException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public FileUploadException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, null, cause);
    }
}
