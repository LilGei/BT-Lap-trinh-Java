package com.oism.presentation.controller;

import com.oism.application.dto.AuthUser.*;

import com.oism.application.dto.AuthUser;
import com.oism.domain.enums.RoleName;
import com.oism.domain.enums.UserStatus;
import com.oism.domain.model.Role;
import com.oism.domain.model.User;
import com.oism.domain.model.UserBranch;
import com.oism.domain.repository.RoleRepository;
import com.oism.domain.repository.UserBranchRepository;
import com.oism.domain.repository.UserRepository;

import com.oism.domain.repository.BranchRepository;
import com.oism.domain.exception.BusinessException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/** FR-AUTH-03: Owner tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¡o/khoÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ tÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â i khoÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£n Staff, Cashier vÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â  gÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡n hÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â vÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â o cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡c chi nhÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡nh ("works at"). */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('OWNER')")
@RequiredArgsConstructor
public class UserController {
    private final UserRepository users;
    private final RoleRepository roles;
    private final UserBranchRepository userBranches;
    private final BranchRepository branches;
    private final PasswordEncoder encoder;

    public record CreateUserRequest(@NotBlank String fullName, @Email String email, String phone,
                                    @NotBlank @Size(min = 8, max = 72) String password,
                                    @NotNull RoleName role, List<UUID> branchIds) {}
    public record BranchesRequest(@NotNull List<UUID> branchIds) {}
    public record UserDto(UUID id, String fullName, String email, String phone, RoleName role,
                          UserStatus status, List<UUID> branchIds) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<UserDto> list(@AuthenticationPrincipal AuthUser me) {
        List<User> list = users.findByTenantIdOrderByFullNameAsc(me.tenantId());
        Map<UUID, List<UUID>> byUser = userBranches.findByUserIdIn(list.stream().map(User::getId).toList()).stream()
                .collect(Collectors.groupingBy(UserBranch::getUserId,
                        Collectors.mapping(UserBranch::getBranchId, Collectors.toList())));
        return list.stream().map(u -> dto(u, byUser.getOrDefault(u.getId(), List.of()))).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserDto create(@Valid @RequestBody CreateUserRequest r, @AuthenticationPrincipal AuthUser me) {
        if (r.role() == RoleName.OWNER) throw BusinessException.badRequest("Only STAFF or CASHIER accounts can be created");
        boolean hasEmail = r.email() != null && !r.email().isBlank();
        boolean hasPhone = r.phone() != null && !r.phone().isBlank();
        if (!hasEmail && !hasPhone) throw BusinessException.badRequest("Email or phone is required");
        if (hasEmail && users.existsByEmailIgnoreCase(r.email())) throw BusinessException.conflict("Email already used");
        if (hasPhone && users.existsByPhone(r.phone())) throw BusinessException.conflict("Phone already used");
        List<UUID> branchIds = distinct(r.branchIds());
        branchIds.forEach(branches::requireActive);

        User u = new User();
        u.setTenantId(me.tenantId());
        u.setRole(roles.findByName(r.role()).orElseThrow(() -> BusinessException.notFound("Role")));
        u.setEmail(hasEmail ? r.email() : null);
        u.setPhone(hasPhone ? r.phone() : null);
        u.setFullName(r.fullName().trim());
        u.setPasswordHash(encoder.encode(r.password()));
        u = users.save(u);
        saveBranches(u.getId(), branchIds);
        return dto(u, branchIds);
    }

    /** Thay toÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â n bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ danh sÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ch chi nhÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡nh mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â  user lÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â m viÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¡c. */
    @PutMapping("/{id}/branches")
    @Transactional
    public UserDto setBranches(@PathVariable UUID id, @Valid @RequestBody BranchesRequest r,
                               @AuthenticationPrincipal AuthUser me) {
        User u = own(id, me);
        List<UUID> branchIds = distinct(r.branchIds());
        branchIds.forEach(branches::requireActive);
        userBranches.deleteByUser(id);
        saveBranches(id, branchIds);
        return dto(u, branchIds);
    }

    /** ACTIVE / LOCKED / INACTIVE. User khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¹ khoÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ thÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬ mÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºi ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Å¾Ãƒâ€ Ã¢â‚¬â„¢ng nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­p ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â£c. */
    @PatchMapping("/{id}/status")
    @Transactional
    public UserDto setStatus(@PathVariable UUID id, @RequestParam UserStatus value, @AuthenticationPrincipal AuthUser me) {
        User u = own(id, me);
        if (u.getId().equals(me.userId()) && value != UserStatus.ACTIVE)
            throw BusinessException.badRequest("You cannot lock or deactivate yourself");
        u.setStatus(value);
        return dto(u, userBranches.findByUserId(id).stream().map(UserBranch::getBranchId).toList());
    }

    private User own(UUID id, AuthUser me) {
        return users.findById(id).filter(x -> x.getTenantId().equals(me.tenantId()))
                .orElseThrow(() -> BusinessException.notFound("User"));
    }

    private void saveBranches(UUID userId, List<UUID> branchIds) {
        for (UUID b : branchIds) {
            UserBranch ub = new UserBranch();
            ub.setUserId(userId);
            ub.setBranchId(b);
            userBranches.save(ub);
        }
    }

    private static List<UUID> distinct(List<UUID> ids) {
        return ids == null ? List.of() : new ArrayList<>(new LinkedHashSet<>(ids));
    }

    private static UserDto dto(User u, List<UUID> branchIds) {
        return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole().getName(),
                u.getStatus(), branchIds);
    }
}
