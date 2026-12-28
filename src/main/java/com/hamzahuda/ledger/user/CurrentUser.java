package com.hamzahuda.ledger.user;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/**
 * Temporary way of getting the user id of the current request
 * Unsafe, to be replaced with JWT auth
 */
@Component
public class CurrentUser {

    private static final String HEADER = "X-User-Id";

    private final HttpServletRequest request;

    public CurrentUser(HttpServletRequest request) {
        this.request = request;
    }

    public UUID id() {
        String value = request.getHeader(HEADER);
        if (value == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing " + HEADER + " header");
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid " + HEADER + " header");
        }
    }
}