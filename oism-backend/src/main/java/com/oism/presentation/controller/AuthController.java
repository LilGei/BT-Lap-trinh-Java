package com.oism.presentation.controller;

import com.oism.application.dto.AuthDtos.*;
import com.oism.application.dto.AuthUser.*;

import com.oism.application.dto.AuthUser;
import com.oism.application.service.AuthService;
import com.oism.domain.model.RefreshToken;
import com.oism.domain.model.Tenant;
import com.oism.infrastructure.security.SecurityConfig;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** FR-AUTH-01/02. 4 endpoint POST ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â§u lÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â  public (khai bÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡o trong SecurityConfig); /me cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â§n Bearer token. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;

    @PostMapping("/register-tenant")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerTenant(@Valid @RequestBody RegisterTenantRequest req) { return service.registerTenant(req); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) { return service.login(req); }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req) { return service.refresh(req.refreshToken()); }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest req) { service.logout(req.refreshToken()); }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal AuthUser me) { return service.me(me); }
}
