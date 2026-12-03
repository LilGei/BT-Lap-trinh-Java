package com.oism.domain.repository;

import com.oism.domain.model.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    boolean existsByCodeIgnoreCase(String code);

    default Branch requireActive(UUID id) {
        Branch b = findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Branch not found"));
        if (!b.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Branch is inactive");
        }
        return b;
    }
}