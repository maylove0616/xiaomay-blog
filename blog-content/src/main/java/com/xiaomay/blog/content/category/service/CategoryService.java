package com.xiaomay.blog.content.category.service;

import com.xiaomay.blog.content.category.api.dto.CategoryResponse;
import com.xiaomay.blog.content.category.api.dto.CreateCategoryRequest;
import com.xiaomay.blog.content.category.api.dto.UpdateCategoryRequest;
import com.xiaomay.blog.content.article.api.dto.PageResponse;

import java.util.List;

public interface CategoryService {

    CategoryResponse create(CreateCategoryRequest request);

    List<CategoryResponse> findAll();

    PageResponse<CategoryResponse> findPage(int page, int size, String keyword, String status);

    CategoryResponse update(Long id, UpdateCategoryRequest request);

    void delete(Long id);
}
