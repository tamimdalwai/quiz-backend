package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.CategoryPayload;
import com.quizplatform.quiz.entity.Category;
import com.quizplatform.quiz.service.CategoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CategoryController
 *
 * Provides CRUD operations for quiz categories.
 * Supports role-based access:
 *  - ADMIN: Full control (create/update/delete/view)
 *  - TEACHER: Create/update/view
 *  - STUDENT: Read-only access
 *
 * Implements enterprise-level logging, audit traceability, and defensive validation.
 */
@Slf4j
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    // ──────────────────────────────── CREATE ──────────────────────────────── //

    /**
     * Creates a new quiz category.
     *
     * @param payload Category creation payload.
     * @return Created Category entity.
     */
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PostMapping
    public ResponseEntity<Category> create(@Valid @RequestBody CategoryPayload payload) {
        log.info("Category creation initiated: name='{}'", payload.name());
        Category createdCategory = categoryService.create(payload.name(), payload.description());
        log.info("Category successfully created: id={}, name='{}'", createdCategory.getId(), createdCategory.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdCategory);
    }

    // ──────────────────────────────── READ ──────────────────────────────── //

    /**
     * Retrieves a list of all categories.
     *
     * @return List of Category entities.
     */
    @GetMapping
    public ResponseEntity<List<Category>> list() {
        log.debug("Fetching all categories...");
        List<Category> categories = categoryService.list();
        log.info("Retrieved {} categories", categories.size());
        return ResponseEntity.ok(categories);
    }

    /**
     * Fetches a category by ID.
     *
     * @param id Category ID.
     * @return Category entity.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Category> get(@PathVariable @NotNull Long id) {
        log.debug("Fetching category details for ID={}", id);
        Category category = categoryService.get(id);
        log.info("Fetched category: id={}, name='{}'", category.getId(), category.getName());
        return ResponseEntity.ok(category);
    }

    // ──────────────────────────────── UPDATE ──────────────────────────────── //

    /**
     * Updates an existing category.
     *
     * @param id      Category ID.
     * @param payload Category update payload.
     * @return Updated Category entity.
     */
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<Category> update(
            @PathVariable @NotNull Long id,
            @Valid @RequestBody CategoryPayload payload) {

        log.info("Category update initiated: id={}, newName='{}'", id, payload.name());
        Category updatedCategory = categoryService.update(id, payload.name(), payload.description());
        log.info("Category update successful: id={}, updatedName='{}'", updatedCategory.getId(), updatedCategory.getName());
        return ResponseEntity.ok(updatedCategory);
    }

    // ──────────────────────────────── DELETE ──────────────────────────────── //

    /**
     * Deletes a category (Admin only).
     *
     * @param id Category ID.
     * @return No content upon successful deletion.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @NotNull Long id) {
        log.warn("Category deletion requested: id={}", id);
        categoryService.delete(id);
        log.info("Category successfully deleted: id={}", id);
        return ResponseEntity.noContent().build();
    }
}
