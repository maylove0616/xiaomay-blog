package com.xiaomay.blog.comment.service;

import com.xiaomay.blog.comment.api.dto.CommentResponse;
import com.xiaomay.blog.comment.api.dto.CreateCommentRequest;
import com.xiaomay.blog.comment.api.dto.PageResponse;
import com.xiaomay.blog.comment.domain.Comment;
import com.xiaomay.blog.comment.exception.ResourceNotFoundException;
import com.xiaomay.blog.comment.repository.CommentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;

    public CommentServiceImpl(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    @Override
    public CommentResponse create(CreateCommentRequest request) {
        if (request.articleId() == null || request.articleId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "articleId must be > 0");
        }
        if (request.userId() == null || request.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId must be > 0");
        }

        Long parentId = request.parentId();
        if (parentId != null) {
            if (parentId <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "parentId must be > 0");
            }
            Comment parent = commentRepository.findById(parentId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parent comment not found: " + parentId));
            if (!parent.articleId().equals(request.articleId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parent comment article mismatch");
            }
        }

        Comment comment = new Comment(
                null,
                request.articleId(),
                parentId,
                request.userId(),
                request.username().trim(),
                request.content().trim(),
                "NORMAL",
                null,
                null
        );
        return toResponse(commentRepository.create(comment));
    }

    @Override
    public List<CommentResponse> find(Long articleId, Long userId, String status) {
        if (articleId != null && articleId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "articleId must be > 0");
        }
        if (userId != null && userId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId must be > 0");
        }
        String normalizedStatus = normalizeStatus(status, true);
        return commentRepository.find(articleId, userId, normalizedStatus).stream().map(this::toResponse).toList();
    }

    @Override
    public PageResponse<CommentResponse> findPage(
            Long articleId,
            Long userId,
            String status,
            String keyword,
            String articleTitleKeyword,
            int page,
            int size
    ) {
        if (articleId != null && articleId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "articleId must be > 0");
        }
        if (userId != null && userId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId must be > 0");
        }
        if (page <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be > 0");
        }
        if (size <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "size must be > 0");
        }
        String normalizedStatus = normalizeStatus(status, true);
        String normalizedKeyword = normalizeKeyword(keyword);
        String normalizedArticleTitleKeyword = normalizeKeyword(articleTitleKeyword);
        int offset = (page - 1) * size;
        List<CommentResponse> items = commentRepository.findPage(
                articleId,
                userId,
                normalizedStatus,
                normalizedKeyword,
                normalizedArticleTitleKeyword,
                offset,
                size
        ).stream().map(this::toResponse).toList();
        long total = commentRepository.count(
                articleId,
                userId,
                normalizedStatus,
                normalizedKeyword,
                normalizedArticleTitleKeyword
        );
        return new PageResponse<>(items, total, page, size);
    }

    @Override
    public CommentResponse updateStatus(Long id, String status) {
        String normalizedStatus = normalizeStatus(status, false);
        boolean updated = commentRepository.updateStatus(id, normalizedStatus);
        if (!updated) {
            throw new ResourceNotFoundException("Comment not found: " + id);
        }
        return commentRepository.findById(id).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found: " + id));
    }

    @Override
    public void delete(Long id) {
        boolean deleted = commentRepository.deleteById(id);
        if (!deleted) {
            throw new ResourceNotFoundException("Comment not found: " + id);
        }
    }

    @Override
    public int deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ids must not be empty");
        }
        for (Long id : ids) {
            if (id == null || id <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ids must all be > 0");
            }
        }
        return commentRepository.deleteByIds(ids);
    }

    private String normalizeStatus(String status, boolean nullable) {
        if (status == null || status.isBlank()) {
            if (nullable) {
                return null;
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must not be blank");
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!"NORMAL".equals(normalized) && !"HIDDEN".equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must be NORMAL or HIDDEN");
        }
        return normalized;
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim();
    }

    private CommentResponse toResponse(Comment comment) {
        return new CommentResponse(
                comment.id(),
                comment.articleId(),
                comment.parentId(),
                comment.userId(),
                comment.username(),
                comment.content(),
                comment.status(),
                comment.createdAt(),
                comment.updatedAt()
        );
    }
}
