package com.example.blog.common;

public class BizException extends RuntimeException {

    private final int status;

    public BizException(int status, String message) {
        super(message);
        this.status = status;
    }

    public BizException(String message) {
        this(400, message);
    }

    public int getStatus() {
        return status;
    }
}
