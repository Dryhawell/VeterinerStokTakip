package com.veteriner.service;

/** Mesajı doğrudan kullanıcıya gösterilebilen API hatası. */
public class ApiException extends RuntimeException {
    public ApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
