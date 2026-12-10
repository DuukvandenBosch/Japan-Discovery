package com.wanderlist.common;

/** The caller can see the resource but may not perform this action on it (HTTP 403). */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
