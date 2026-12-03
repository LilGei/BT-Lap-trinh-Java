package com.oism.presentation.controller;

import com.oism.application.dto.AuthUser.*;
import com.oism.application.dto.CatalogDtos.*;

import com.oism.domain.model.Category;
import com.oism.domain.repository.CategoryRepository;
import com.oism.domain.repository.ProductRepository;

import com.oism.domain.exception.BusinessException;
import com.oism.infrastructure.persistence.EntityLookup;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** FR-PROD-01: danh mÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â¥c phÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢n cÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¥p (trÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â£ danh sÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ch phÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â³ng cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â³ parentId; client tÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â± dÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â±ng cÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢y). */
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {
    private static final String WRITE = "hasRole('OWNER')";
    private final CategoryRepository categories;
    private final ProductRepository products;

    @GetMapping
    @Transactional(readOnly = true)
    public List<CategoryDto> list() {
        return categories.findAllByOrderByNameAsc().stream().map(CategoryController::dto).toList();
    }

    @PostMapping
    @PreAuthorize(WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CategoryDto create(@Valid @RequestBody CategoryRequest r) {
        if (r.parentId() != null) EntityLookup.require(categories, r.parentId(), "Parent category");
        String name = r.name().trim();
        if (categories.existsByParentIdAndNameIgnoreCase(r.parentId(), name))
            throw BusinessException.conflict("Category name already exists at this level");
        Category c = new Category();
        c.setName(name);
        c.setParentId(r.parentId());
        return dto(categories.save(c));
    }

    @PutMapping("/{id}")
    @PreAuthorize(WRITE)
    @Transactional
    public CategoryDto update(@PathVariable UUID id, @Valid @RequestBody CategoryRequest r) {
        Category c = EntityLookup.require(categories, id, "Category");
        if (r.parentId() != null) {
            EntityLookup.require(categories, r.parentId(), "Parent category");
            UUID cur = r.parentId();
            for (int guard = 0; cur != null && guard < 100; guard++) {   // chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ng vÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â²ng lÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â·p cha-con
                if (cur.equals(id)) throw BusinessException.badRequest("A category cannot be its own ancestor");
                cur = categories.findById(cur).map(Category::getParentId).orElse(null);
            }
        }
        c.setName(r.name().trim());
        c.setParentId(r.parentId());
        return dto(c);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(WRITE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable UUID id) {
        Category c = EntityLookup.require(categories, id, "Category");
        if (categories.existsByParentId(id)) throw BusinessException.conflict("Category has sub-categories");
        if (products.existsByCategoryId(id)) throw BusinessException.conflict("Category still has products");
        categories.delete(c);
    }

    private static CategoryDto dto(Category c) { return new CategoryDto(c.getId(), c.getParentId(), c.getName()); }
}
