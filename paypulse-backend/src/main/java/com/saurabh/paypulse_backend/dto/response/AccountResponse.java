package com.saurabh.paypulse_backend.dto.response;

import com.saurabh.paypulse_backend.entity.Account;
import com.saurabh.paypulse_backend.entity.Role;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.RoleName;

import java.util.*;
import java.util.stream.Collectors;

public record AccountResponse(
        UUID id,
        String displayName,
        String email,
        String handle,
        AccountStatus status,
        Set<RoleName> roles) {
    public static AccountResponse from(Account a) {
        return new AccountResponse(
                a.getId(),
                a.getDisplayName(),
                a.getEmail(),
                a.getHandle(),
                a.getStatus(),
                a.getRoleNames().stream().map(Role::getName).collect(Collectors.toSet()));
    }
}
