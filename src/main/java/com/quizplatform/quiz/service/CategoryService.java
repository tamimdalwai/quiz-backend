package com.quizplatform.quiz.service;

import com.quizplatform.quiz.entity.Category;
import com.quizplatform.quiz.repository.CategoryRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository repo;

    public CategoryService(CategoryRepository repo) {
        this.repo = repo;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Category create(String name, String description) {
        if (repo.existsByName(name)) {
            throw new IllegalArgumentException("Category already exists: " + name);
        }
        Category c = Category.builder().name(name).description(description).build();
        return repo.save(c);
    }

    @Transactional(readOnly = true)
    public List<Category> list() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public Category get(Long id) {
        return repo.findById(id).orElseThrow(() -> new EntityNotFoundException("Not found: " + id));
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Category update(Long id, String name, String description) {
        Category c = get(id);
        if (name != null && !name.isBlank() && !name.equals(c.getName())) {
            if (repo.existsByName(name)) throw new IllegalArgumentException("Category exists: " + name);
            c.setName(name);
        }
        c.setDescription(description);
        return repo.save(c);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void delete(Long id) {
        if (!repo.existsById(id)) throw new EntityNotFoundException("Not found: " + id);
        repo.deleteById(id);
    }
}
