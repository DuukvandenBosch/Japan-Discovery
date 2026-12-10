package com.wanderlist.common;

/** An external dependency (such as the places provider) is unavailable (HTTP 503). */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
