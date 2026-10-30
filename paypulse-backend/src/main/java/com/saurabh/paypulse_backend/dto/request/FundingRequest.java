package com.saurabh.paypulse_backend.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record FundingRequest(
        @NotNull
        @Positive
        @Digits(integer = 17, fraction = 2)
        BigDecimal amount
) {}