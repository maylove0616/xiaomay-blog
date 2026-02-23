package com.xiaomay.blog.content.file.service;

import com.xiaomay.blog.content.article.api.dto.PageResponse;
import com.xiaomay.blog.content.file.api.dto.FileObjectResponse;
import com.xiaomay.blog.content.file.domain.FileObject;
import com.xiaomay.blog.content.file.repository.FileObjectRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class FileObjectService {

    private static final Logger log = LoggerFactory.getLogger(FileObjectService.class);

    private final FileObjectRepository fileObjectRepository;
    private final FileStorageService fileStorageService;

    public FileObjectService(FileObjectRepository fileObjectRepository, FileStorageService fileStorageService) {
        this.fileObjectRepository = fileObjectRepository;
        this.fileStorageService = fileStorageService;
    }

    public PageResponse<FileObjectResponse> findPage(int page, int size, String bizType, String keyword, LocalDate startDate, LocalDate endDate) {
        int offset = (page - 1) * size;
        List<FileObjectResponse> items = fileObjectRepository.findPage(offset, size, bizType, keyword, startDate, endDate)
                .stream()
                .map(this::toResponse)
                .toList();
        long total = fileObjectRepository.count(bizType, keyword, startDate, endDate);
        return new PageResponse<>(items, total, page, size);
    }

    public void deleteById(Long id) {
        FileObject object = fileObjectRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "file not found"));
        log.debug("start delete file object: id={}, objectKey={}", id, object.objectKey());
        fileStorageService.delete(object.objectKey());
        boolean deleted = fileObjectRepository.deleteById(id);
        if (!deleted) {
            throw new ResponseStatusException(NOT_FOUND, "file not found");
        }
        log.info("delete file object success: id={}, objectKey={}", id, object.objectKey());
    }

    private FileObjectResponse toResponse(FileObject item) {
        return new FileObjectResponse(
                item.id(),
                item.bizType(),
                item.originName(),
                item.objectKey(),
                item.size(),
                item.contentType(),
                item.url(),
                item.uploaderId(),
                item.createdAt()
        );
    }
}
