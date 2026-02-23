package com.xiaomay.blog.comment.api;

import com.xiaomay.blog.comment.api.dto.BatchDeleteCommentsRequest;
import com.xiaomay.blog.comment.api.dto.CommentResponse;
import com.xiaomay.blog.comment.api.dto.CreateCommentRequest;
import com.xiaomay.blog.comment.api.dto.PageResponse;
import com.xiaomay.blog.comment.api.dto.UpdateCommentStatusRequest;
import com.xiaomay.blog.comment.repository.CommentRepository;
import com.xiaomay.blog.comment.security.SecurityUserPrincipal;
import com.xiaomay.blog.comment.service.CommentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;
    private final CommentRepository commentRepository;

    public CommentController(CommentService commentService, CommentRepository commentRepository) {
        this.commentService = commentService;
        this.commentRepository = commentRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public CommentResponse create(
            @AuthenticationPrincipal SecurityUserPrincipal currentUser,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        CreateCommentRequest trustedRequest = new CreateCommentRequest(
                request.articleId(),
                request.parentId(),
                currentUser.userId(),
                currentUser.username(),
                request.content()
        );
        return commentService.create(trustedRequest);
    }

    @GetMapping
    public List<CommentResponse> find(
            @RequestParam(name = "articleId", required = false) @Min(value = 1, message = "articleId must be >= 1") Long articleId,
            @RequestParam(name = "userId", required = false) @Min(value = 1, message = "userId must be >= 1") Long userId,
            @RequestParam(name = "status", required = false) String status
    ) {
        return commentService.find(articleId, userId, status);
    }

    @GetMapping("/page")
    public PageResponse<CommentResponse> findPage(
            @RequestParam(name = "articleId", required = false) @Min(value = 1, message = "articleId must be >= 1") Long articleId,
            @RequestParam(name = "userId", required = false) @Min(value = 1, message = "userId must be >= 1") Long userId,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "articleTitleKeyword", required = false) String articleTitleKeyword,
            @RequestParam(name = "page", defaultValue = "1") @Min(value = 1, message = "page must be >= 1") int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(value = 1, message = "size must be >= 1") int size
    ) {
        return commentService.findPage(articleId, userId, status, keyword, articleTitleKeyword, page, size);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('perm:comment:moderate')")
    public CommentResponse updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateCommentStatusRequest request
    ) {
        return commentService.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void delete(
            @AuthenticationPrincipal SecurityUserPrincipal currentUser,
            @PathVariable("id") Long id
    ) {
        if (!isManager(currentUser.role())) {
            Long ownerId = commentRepository.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found: " + id))
                    .userId();
            if (!currentUser.userId().equals(ownerId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Insufficient role");
            }
        }
        commentService.delete(id);
    }

    @PostMapping("/batch-delete")
    @PreAuthorize("hasAuthority('perm:comment:moderate')")
    public Map<String, Integer> batchDelete(
            @Valid @RequestBody BatchDeleteCommentsRequest request
    ) {
        int deleted = commentService.deleteBatch(request.ids());
        return Map.of("deleted", deleted);
    }

    private boolean isManager(String role) {
        return "ADMIN".equals(role) || "EDITOR".equals(role);
    }
}
