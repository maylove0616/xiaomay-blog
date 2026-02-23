package com.xiaomay.blog.content.tag.service;

import com.xiaomay.blog.content.exception.ResourceNotFoundException;
import com.xiaomay.blog.content.article.api.dto.PageResponse;
import com.xiaomay.blog.content.tag.api.dto.BatchDeleteTagsResponse;
import com.xiaomay.blog.content.tag.api.dto.CreateTagRequest;
import com.xiaomay.blog.content.tag.api.dto.TagResponse;
import com.xiaomay.blog.content.tag.api.dto.UpdateTagRequest;
import com.xiaomay.blog.content.tag.domain.Tag;
import com.xiaomay.blog.content.tag.repository.TagRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class TagServiceImpl implements TagService {

    private final TagRepository tagRepository;

    public TagServiceImpl(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    @Override
    public TagResponse create(CreateTagRequest request) {
        tagRepository.findByName(request.name()).ifPresent(t -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tag name already exists");
        });

        Tag tag = new Tag(
                null,
                request.name().trim(),
                request.description(),
                request.sort() == null ? 0 : request.sort(),
                request.status() == null || request.status().isBlank() ? "ENABLED" : request.status(),
                null,
                null
        );
        return toResponse(tagRepository.create(tag));
    }

    @Override
    public List<TagResponse> findAll() {
        return tagRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public PageResponse<TagResponse> findPage(int page, int size, String sortMode, String keyword, String status) {
        if (page <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be > 0");
        }
        if (size <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "size must be > 0");
        }
        String normalizedSortMode = normalizeSortMode(sortMode);
        int offset = (page - 1) * size;
        List<TagResponse> items = tagRepository.findPage(offset, size, normalizedSortMode, keyword, status).stream().map(this::toResponse).toList();
        long total = tagRepository.count(keyword, status);
        return new PageResponse<>(items, total, page, size);
    }

    @Override
    public TagResponse update(Long id, UpdateTagRequest request) {
        Tag old = tagRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tag not found: " + id));

        tagRepository.findByName(request.name()).ifPresent(found -> {
            if (!found.id().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Tag name already exists");
            }
        });

        Tag toUpdate = new Tag(
                old.id(),
                request.name().trim(),
                request.description(),
                request.sort() == null ? 0 : request.sort(),
                request.status() == null || request.status().isBlank() ? "ENABLED" : request.status(),
                old.createdAt(),
                old.updatedAt()
        );

        boolean updated = tagRepository.update(toUpdate);
        if (!updated) {
            throw new ResourceNotFoundException("Tag not found: " + id);
        }
        return toResponse(tagRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tag not found: " + id)));
    }

    @Override
    public void delete(Long id) {
        if (tagRepository.countArticlesByTagId(id) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag is used by articles and cannot be deleted");
        }
        boolean deleted = tagRepository.deleteById(id);
        if (!deleted) {
            throw new ResourceNotFoundException("Tag not found: " + id);
        }
    }

    @Override
    public BatchDeleteTagsResponse deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ids must not be empty");
        }

        List<Long> normalized = new ArrayList<>(new LinkedHashSet<>(ids));
        List<Long> toDelete = new ArrayList<>();
        List<Long> blocked = new ArrayList<>();

        for (Long id : normalized) {
            if (id == null || id <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ids must all be > 0");
            }
            tagRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Tag not found: " + id));
            if (tagRepository.countArticlesByTagId(id) > 0) {
                blocked.add(id);
            } else {
                toDelete.add(id);
            }
        }

        int deleted = toDelete.isEmpty() ? 0 : tagRepository.deleteByIds(toDelete);
        return new BatchDeleteTagsResponse(deleted, blocked.size(), blocked);
    }

    @Override
    public TagResponse mergeToTarget(Long sourceTagId, Long targetTagId) {
        if (sourceTagId == null || sourceTagId <= 0 || targetTagId == null || targetTagId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sourceTagId and targetTagId must be > 0");
        }
        if (sourceTagId.equals(targetTagId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sourceTagId and targetTagId must be different");
        }

        Tag source = tagRepository.findById(sourceTagId)
                .orElseThrow(() -> new ResourceNotFoundException("Tag not found: " + sourceTagId));
        Tag target = tagRepository.findById(targetTagId)
                .orElseThrow(() -> new ResourceNotFoundException("Tag not found: " + targetTagId));

        tagRepository.mergeTagToTarget(source.id(), target.id());
        tagRepository.deleteById(source.id());

        return toResponse(tagRepository.findById(target.id())
                .orElseThrow(() -> new ResourceNotFoundException("Tag not found: " + targetTagId)));
    }

    private String normalizeSortMode(String sortMode) {
        if (sortMode == null || sortMode.isBlank()) {
            return "default";
        }
        String normalized = sortMode.trim();
        if ("default".equals(normalized) || "articleDesc".equals(normalized) || "articleAsc".equals(normalized)) {
            return normalized;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sortMode must be default, articleDesc or articleAsc");
    }

    private TagResponse toResponse(Tag tag) {
        return new TagResponse(
                tag.id(),
                tag.name(),
                tag.description(),
                tag.sort(),
                tag.status(),
                tagRepository.countArticlesByTagId(tag.id()),
                tag.createdAt(),
                tag.updatedAt()
        );
    }
}
