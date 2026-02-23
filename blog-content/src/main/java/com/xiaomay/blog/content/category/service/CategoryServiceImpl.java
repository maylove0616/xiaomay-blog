package com.xiaomay.blog.content.category.service;

import com.xiaomay.blog.content.category.api.dto.CategoryResponse;
import com.xiaomay.blog.content.category.api.dto.CreateCategoryRequest;
import com.xiaomay.blog.content.category.api.dto.UpdateCategoryRequest;
import com.xiaomay.blog.content.article.api.dto.PageResponse;
import com.xiaomay.blog.content.category.domain.Category;
import com.xiaomay.blog.content.category.repository.CategoryRepository;
import com.xiaomay.blog.content.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryServiceImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public CategoryResponse create(CreateCategoryRequest request) {
        categoryRepository.findByName(request.name()).ifPresent(c -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category name already exists");
        });

        Category category = new Category(
                null,
                request.name().trim(),
                request.description(),
                request.sort() == null ? 0 : request.sort(),
                request.status() == null || request.status().isBlank() ? "ENABLED" : request.status(),
                null,
                null
        );
        return toResponse(categoryRepository.create(category));
    }

    @Override
    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public PageResponse<CategoryResponse> findPage(int page, int size, String keyword, String status) {
        if (page <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be > 0");
        }
        if (size <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "size must be > 0");
        }
        int offset = (page - 1) * size;
        List<CategoryResponse> items = categoryRepository.findPage(offset, size, keyword, status).stream().map(this::toResponse).toList();
        long total = categoryRepository.count(keyword, status);
        return new PageResponse<>(items, total, page, size);
    }

    @Override
    public CategoryResponse update(Long id, UpdateCategoryRequest request) {
        Category old = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));

        categoryRepository.findByName(request.name()).ifPresent(found -> {
            if (!found.id().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Category name already exists");
            }
        });

        Category toUpdate = new Category(
                old.id(),
                request.name().trim(),
                request.description(),
                request.sort() == null ? 0 : request.sort(),
                request.status() == null || request.status().isBlank() ? "ENABLED" : request.status(),
                old.createdAt(),
                old.updatedAt()
        );
        boolean updated = categoryRepository.update(toUpdate);
        if (!updated) {
            throw new ResourceNotFoundException("Category not found: " + id);
        }
        return toResponse(categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id)));
    }

    @Override
    public void delete(Long id) {
        if (categoryRepository.countArticlesByCategoryId(id) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category is used by articles and cannot be deleted");
        }
        boolean deleted = categoryRepository.deleteById(id);
        if (!deleted) {
            throw new ResourceNotFoundException("Category not found: " + id);
        }
    }

    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.id(),
                category.name(),
                category.description(),
                category.sort(),
                category.status(),
                categoryRepository.countArticlesByCategoryId(category.id()),
                category.createdAt(),
                category.updatedAt()
        );
    }
}
