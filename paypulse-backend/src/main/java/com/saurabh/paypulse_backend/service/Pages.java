package com.saurabh.paypulse_backend.service;

import static com.saurabh.paypulse_backend.exception.Errors.invalid;

import org.springframework.data.domain.PageRequest;

public final class Pages {
    private Pages() {}

    public static PageRequest of(int page, int size) {
        if (page < 0 || page > 1000000 || size < 1 || size > 100) {
            throw invalid("Page must be 0-1000000, size must be 1-100");
        }
        return PageRequest.of(page, size);
    }
}
