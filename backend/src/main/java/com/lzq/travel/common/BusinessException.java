package com.lzq.travel.common;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;
    public BusinessException(String message) { this(400, message); }
    public BusinessException(int code, String message) { super(message); this.code = code; }
    public static BusinessException of(String message) { return new BusinessException(message); }
}
