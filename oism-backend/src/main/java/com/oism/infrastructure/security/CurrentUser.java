package com.oism.infrastructure.security;

import com.oism.domain.model.Role;

import com.oism.application.dto.AuthUser;

import java.util.UUID;

public record CurrentUser(UUID tenantId, UUID userId, String role) implements AuthUser {
    public boolean hasRole(String expected) { return role.equals(expected); }
}
