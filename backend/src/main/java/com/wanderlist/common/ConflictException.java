package com.wanderlist.common;

/** The request conflicts with existing state (HTTP 409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
