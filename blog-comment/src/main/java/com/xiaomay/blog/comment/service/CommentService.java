package com.xiaomay.blog.comment.service;

import com.xiaomay.blog.comment.api.dto.CommentResponse;
import com.xiaomay.blog.comment.api.dto.CreateCommentRequest;
import com.xiaomay.blog.comment.api.dto.PageResponse;

import java.util.List;

public interface CommentService {

    CommentResponse create(CreateCommentRequest request);

    List<CommentResponse> find(Long articleId, Long userId, String status);

    PageResponse<CommentResponse> findPage(
            Long articleId,
            Long userId,
            String status,
            String keyword,
            String articleTitleKeyword,
            int page,
            int size
    );

    CommentResponse updateStatus(Long id, String status);

    void delete(Long id);

    int deleteBatch(List<Long> ids);
}
