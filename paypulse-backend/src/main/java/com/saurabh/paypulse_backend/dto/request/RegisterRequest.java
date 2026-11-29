package com.saurabh.paypulse_backend.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {

    @NotBlank
    @Size(max = 100)
    private String displayName;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String handle;

    @NotBlank
    @Size(min = 8)
    private String password;
}