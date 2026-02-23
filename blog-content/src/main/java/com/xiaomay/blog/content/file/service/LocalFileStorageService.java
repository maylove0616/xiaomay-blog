package com.xiaomay.blog.content.file.service;

import com.xiaomay.blog.content.file.config.FileStorageProperties;
import com.xiaomay.blog.content.file.domain.StoredFile;
import com.xiaomay.blog.content.file.service.support.FileNameHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@ConditionalOnProperty(prefix = "blog.file", name = "storage-type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);

    private final FileStorageProperties properties;

    public LocalFileStorageService(FileStorageProperties properties) {
        this.properties = properties;
    }

    @Override
    public StoredFile store(MultipartFile file) {
        String objectKey = FileNameHelper.generateObjectKey(file.getOriginalFilename(), file.getContentType());
        Path target = resolveUploadPath().resolve(objectKey).normalize();
        log.debug("local store start: objectKey={}, target={}", objectKey, target);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            String url = normalizeBaseUrl(properties.getLocalBaseUrl()) + "/" + objectKey;
            log.info("local store success: objectKey={}, url={}", objectKey, url);
            return new StoredFile(objectKey, url, file.getSize(), file.getContentType());
        } catch (IOException e) {
            log.error("local store failed: objectKey={}", objectKey, e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "failed to save file");
        }
    }

    public Resource load(String objectKey) {
        Path target = resolveUploadPath().resolve(objectKey).normalize();
        if (!Files.exists(target)) {
            log.warn("local file not found: objectKey={}, path={}", objectKey, target);
            throw new ResponseStatusException(NOT_FOUND, "file not found");
        }
        log.debug("local load success: objectKey={}, path={}", objectKey, target);
        return new FileSystemResource(target);
    }

    @Override
    public boolean delete(String objectKey) {
        Path target = resolveUploadPath().resolve(objectKey).normalize();
        if (!Files.exists(target)) {
            log.warn("local delete skipped, file not exists: objectKey={}, path={}", objectKey, target);
            return false;
        }
        try {
            Files.delete(target);
            log.info("local delete success: objectKey={}, path={}", objectKey, target);
            return true;
        } catch (IOException e) {
            log.error("local delete failed: objectKey={}, path={}", objectKey, target, e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "failed to delete local file");
        }
    }

    private Path resolveUploadPath() {
        return Paths.get(properties.getLocalUploadDir());
    }

    private String normalizeBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return "/api/files";
        }
        if (baseUrl.endsWith("/")) {
            return baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl;
    }
}
