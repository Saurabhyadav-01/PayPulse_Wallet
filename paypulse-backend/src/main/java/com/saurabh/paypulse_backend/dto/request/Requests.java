package com.saurabh.paypulse_backend.dto.request;

import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.MerchantKeyScope;
import com.saurabh.paypulse_backend.enums.RefundType;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public final class Requests {
    private Requests() {}

    public record Login(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password) {
        public String toString() {
            return "Login[redacted]";
        }
    }

    public record Profile(@NotBlank @Size(max = 80) String displayName) {}

    public record TransferRequest(
            @NotBlank @Size(max = 40) String payPulseId,
            @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount) {}

    public record Onboard(@NotBlank @Size(max = 100) String businessName) {}

    public record NewKey(@NotNull MerchantKeyScope scope) {}

    public record Destination(@NotBlank @Size(max = 512) String url) {}

    public record NewOrder(
            @NotBlank @Size(max = 100) String merchantOrderId,
            @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
            @Size(max = 255) String description) {}

    public record RefundRequest(@NotNull RefundType mode) {}

    public record ChangeStatus(
            @NotNull AccountStatus status, @NotBlank @Size(max = 160) String reason) {}
}
