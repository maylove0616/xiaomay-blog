package com.xiaomay.blog.content.tag.service;

import com.xiaomay.blog.content.tag.api.dto.BatchDeleteTagsResponse;
import com.xiaomay.blog.content.tag.api.dto.CreateTagRequest;
import com.xiaomay.blog.content.tag.api.dto.TagResponse;
import com.xiaomay.blog.content.tag.api.dto.UpdateTagRequest;
import com.xiaomay.blog.content.article.api.dto.PageResponse;

import java.util.List;

public interface TagService {

    TagResponse create(CreateTagRequest request);

    List<TagResponse> findAll();

    PageResponse<TagResponse> findPage(int page, int size, String sortMode, String keyword, String status);

    TagResponse update(Long id, UpdateTagRequest request);

    void delete(Long id);

    BatchDeleteTagsResponse deleteBatch(List<Long> ids);

    TagResponse mergeToTarget(Long sourceTagId, Long targetTagId);
}
