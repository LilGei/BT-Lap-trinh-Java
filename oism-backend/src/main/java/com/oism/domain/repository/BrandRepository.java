package com.oism.domain.repository;

import com.oism.domain.model.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BrandRepository extends JpaRepository<Brand, UUID> {
    List<Brand> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}