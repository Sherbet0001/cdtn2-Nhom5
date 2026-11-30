package com.marketplace.exceptions;

import lombok.Getter;

@Getter
public final class GeminiException extends AppException {
    private final String model;
    private final String diagnostic;

    public GeminiException(String code, String message, String model, String diagnostic) {
        super(code, message);
        this.model = model;
        this.diagnostic = diagnostic;
    }
}
