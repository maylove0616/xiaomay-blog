package com.xiaomay.blog.content.tag.api;

import com.xiaomay.blog.content.tag.api.dto.BatchDeleteTagsRequest;
import com.xiaomay.blog.content.tag.api.dto.BatchDeleteTagsResponse;
import com.xiaomay.blog.content.tag.api.dto.CreateTagRequest;
import com.xiaomay.blog.content.tag.api.dto.MergeTagsRequest;
import com.xiaomay.blog.content.tag.api.dto.TagResponse;
import com.xiaomay.blog.content.tag.api.dto.UpdateTagRequest;
import com.xiaomay.blog.content.article.api.dto.PageResponse;
import com.xiaomay.blog.content.tag.service.TagService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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

import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('perm:tag:write')")
    public TagResponse create(@Valid @RequestBody CreateTagRequest request) {
        return tagService.create(request);
    }

    @GetMapping
    public List<TagResponse> list() {
        return tagService.findAll();
    }

    @GetMapping("/page")
    public PageResponse<TagResponse> page(
            @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) int size,
            @RequestParam(name = "sortMode", required = false) String sortMode,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status
    ) {
        return tagService.findPage(page, size, sortMode, keyword, status);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('perm:tag:write')")
    public TagResponse update(@PathVariable("id") Long id, @Valid @RequestBody UpdateTagRequest request) {
        return tagService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('perm:tag:write')")
    public void delete(@PathVariable("id") Long id) {
        tagService.delete(id);
    }

    @PostMapping("/batch-delete")
    @PreAuthorize("hasAuthority('perm:tag:write')")
    public BatchDeleteTagsResponse batchDelete(@Valid @RequestBody BatchDeleteTagsRequest request) {
        return tagService.deleteBatch(request.ids());
    }

    @PostMapping("/merge")
    @PreAuthorize("hasAuthority('perm:tag:write')")
    public TagResponse merge(@Valid @RequestBody MergeTagsRequest request) {
        return tagService.mergeToTarget(request.sourceTagId(), request.targetTagId());
    }
}
