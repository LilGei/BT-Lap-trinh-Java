package com.oism.presentation.controller;

import com.oism.application.dto.AuthUser.*;

import com.oism.domain.enums.BranchType;
import com.oism.domain.model.Branch;
import com.oism.domain.model.Tenant;
import com.oism.domain.repository.BranchRepository;

import com.oism.domain.exception.BusinessException;
import com.oism.infrastructure.persistence.EntityLookup;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** FR-AUTH-04. Tenant isolation do Hibernate @TenantId ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£m bÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£o - khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â§n where tenant_id thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â§ cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng. */
@RestController
@RequestMapping("/api/branches")
@RequiredArgsConstructor
public class BranchController {
    private final BranchRepository repo;

    public record BranchRequest(@NotBlank @Size(max = 50) String code, @NotBlank @Size(max = 200) String name,
                                @Size(max = 500) String address, BranchType type) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<Branch> list() { return repo.findAll(); }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Branch get(@PathVariable UUID id) { return EntityLookup.require(repo, id, "Branch"); }

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Branch create(@Valid @RequestBody BranchRequest r) {
        String code = r.code().trim();
        if (repo.existsByCodeIgnoreCase(code))
            throw new BusinessException(HttpStatus.CONFLICT, "Branch code already exists");
        Branch b = new Branch();
        b.setCode(code); b.setName(r.name().trim()); b.setAddress(r.address());
        b.setType(r.type() == null ? BranchType.STORE : r.type());
        return repo.save(b);
    }

    /** FR-PROD: sÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â­a thÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng tin chi nhÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡nh (Owner). ÃƒÆ’Ã¢â‚¬Å¾Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â¢i mÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â£ thÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¬ khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´ng ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â£c trÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng chi nhÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡nh khÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡c. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    @Transactional
    public Branch update(@PathVariable UUID id, @Valid @RequestBody BranchRequest r) {
        Branch b = EntityLookup.require(repo, id, "Branch");
        String code = r.code().trim();
        if (!b.getCode().equalsIgnoreCase(code) && repo.existsByCodeIgnoreCase(code))
            throw new BusinessException(HttpStatus.CONFLICT, "Branch code already exists");
        b.setCode(code); b.setName(r.name().trim()); b.setAddress(r.address());
        if (r.type() != null) b.setType(r.type());
        return b;
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasRole('OWNER')")
    @Transactional
    public Branch toggle(@PathVariable UUID id, @RequestParam boolean value) {
        Branch b = repo.findById(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Branch not found"));
        b.setActive(value);
        return b;
    }
}
