package com.wanderlist.common;

/**
 * The resource does not exist, or the caller may not see it (HTTP 404).
 * Private resources answer 404 rather than 403 so their existence is not revealed.
 */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
