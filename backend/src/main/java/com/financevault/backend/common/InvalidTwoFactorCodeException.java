package com.financevault.backend.common;

public class InvalidTwoFactorCodeException extends RuntimeException {

    public InvalidTwoFactorCodeException(String message) {
        super(message);
    }
}
