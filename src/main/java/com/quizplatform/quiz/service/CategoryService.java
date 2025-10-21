package com.quizplatform.quiz.service;

import com.quizplatform.quiz.entity.Category;
import com.quizplatform.quiz.repository.CategoryRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CategoryService
 *
 * Manages categories:
 * - Create, Read, Update, Delete
 * - Role-based access control enforced
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository repository;

    // ───────────────────────────── CREATE CATEGORY ───────────────────────────── //
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Category create(String name, String description) {
        log.info("Creating category: name={}", name);

        validateName(name);

        if (repository.existsByName(name)) {
            log.warn("Category creation failed, already exists: name={}", name);
            throw new IllegalArgumentException("Category already exists: " + name);
        }

        Category category = Category.builder()
                .name(name)
                .description(description)
                .build();

        Category saved = repository.save(category);
        log.info("Category created successfully: id={} name={}", saved.getId(), saved.getName());
        return saved;
    }

    // ───────────────────────────── LIST ALL CATEGORIES ───────────────────────────── //
    @Transactional(readOnly = true)
    public List<Category> list() {
        log.debug("Fetching all categories");
        return repository.findAll();
    }

    // ───────────────────────────── GET CATEGORY BY ID ───────────────────────────── //
    @Transactional(readOnly = true)
    public Category get(Long id) {
        log.debug("Fetching category by id={}", id);
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Category not found: " + id));
    }

    // ───────────────────────────── UPDATE CATEGORY ───────────────────────────── //
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Category update(Long id, String name, String description) {
        log.info("Updating category id={}", id);

        Category category = get(id);

        if (!isEmpty(name) && !name.equals(category.getName())) {
            validateName(name);
            if (repository.existsByName(name)) {
                log.warn("Category update failed, name already exists: {}", name);
                throw new IllegalArgumentException("Category already exists: " + name);
            }
            category.setName(name);
        }

        if (description != null) {
            category.setDescription(description);
        }

        Category updated = repository.save(category);
        log.info("Category updated successfully: id={} name={}", updated.getId(), updated.getName());
        return updated;
    }

    // ───────────────────────────── DELETE CATEGORY ───────────────────────────── //
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(Long id) {
        log.info("Deleting category id={}", id);
        if (!repository.existsById(id)) {
            log.warn("Category deletion failed, not found: id={}", id);
            throw new EntityNotFoundException("Category not found: " + id);
        }
        repository.deleteById(id);
        log.info("Category deleted successfully: id={}", id);
    }

    // ───────────────────────────── PRIVATE HELPERS ───────────────────────────── //
    private void validateName(String name) {
        if (isEmpty(name)) {
            throw new IllegalArgumentException("Category name cannot be blank");
        }
    }

    private boolean isEmpty(String str) {
        return str == null || str.isBlank();
    }
}
