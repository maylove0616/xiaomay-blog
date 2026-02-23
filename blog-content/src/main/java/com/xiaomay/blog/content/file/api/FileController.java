package com.xiaomay.blog.content.file.api;

import com.xiaomay.blog.content.file.config.FileStorageProperties;
import com.xiaomay.blog.content.file.api.dto.FileUploadResponse;
import com.xiaomay.blog.content.article.api.dto.PageResponse;
import com.xiaomay.blog.content.file.api.dto.FileObjectResponse;
import com.xiaomay.blog.content.file.domain.FileObject;
import com.xiaomay.blog.content.file.domain.StoredFile;
import com.xiaomay.blog.content.file.repository.FileObjectRepository;
import com.xiaomay.blog.content.file.service.FileStorageService;
import com.xiaomay.blog.content.file.service.FileObjectService;
import com.xiaomay.blog.content.file.service.LocalFileStorageService;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Validated
@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final Logger log = LoggerFactory.getLogger(FileController.class);

    private final FileStorageProperties properties;
    private final FileStorageService fileStorageService;
    private final FileObjectService fileObjectService;
    private final FileObjectRepository fileObjectRepository;
    private final Optional<LocalFileStorageService> localFileStorageService;

    public FileController(
            FileStorageProperties properties,
            FileStorageService fileStorageService,
            FileObjectService fileObjectService,
            FileObjectRepository fileObjectRepository,
            Optional<LocalFileStorageService> localFileStorageService
    ) {
        this.properties = properties;
        this.fileStorageService = fileStorageService;
        this.fileObjectService = fileObjectService;
        this.fileObjectRepository = fileObjectRepository;
        this.localFileStorageService = localFileStorageService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('perm:file:manage')")
    public PageResponse<FileObjectResponse> page(
            @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) int size,
            @RequestParam(name = "bizType", required = false) String bizType,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return fileObjectService.findPage(page, size, bizType, keyword, startDate, endDate);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('perm:file:manage')")
    public FileUploadResponse upload(@RequestPart("file") MultipartFile file) {
        log.debug("receive upload request: fileName={}, size={}, contentType={}",
                file == null ? null : file.getOriginalFilename(),
                file == null ? null : file.getSize(),
                file == null ? null : file.getContentType());
        if (file == null || file.isEmpty()) {
            log.warn("reject upload request: empty file");
            throw new ResponseStatusException(BAD_REQUEST, "file is empty");
        }

        if (file.getSize() > properties.getMaxSize().toBytes()) {
            log.warn("reject upload request: file too large, fileName={}, size={}, max={}",
                    file.getOriginalFilename(), file.getSize(), properties.getMaxSize());
            throw new ResponseStatusException(BAD_REQUEST, "file too large, max " + properties.getMaxSize());
        }

        StoredFile storedFile = fileStorageService.store(file);
        log.info("file stored successfully: objectKey={}, url={}, size={}",
                storedFile.objectKey(), storedFile.url(), storedFile.size());
        fileObjectRepository.create(new FileObject(
                null,
                "BLOG",
                file.getOriginalFilename(),
                storedFile.objectKey(),
                storedFile.size(),
                storedFile.contentType(),
                storedFile.url(),
                null,
                null
        ));
        log.debug("file metadata persisted: objectKey={}", storedFile.objectKey());
        return new FileUploadResponse(storedFile.objectKey(), storedFile.url(), storedFile.size(), storedFile.contentType());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('perm:file:manage')")
    public void delete(@PathVariable("id") Long id) {
        fileObjectService.deleteById(id);
    }

    @GetMapping("/{*objectKey}")
    public ResponseEntity<Resource> download(@PathVariable("objectKey") String objectKey) {
        log.debug("receive download request: objectKey={}, storageType={}", objectKey, properties.getStorageType());
        if (!"local".equalsIgnoreCase(properties.getStorageType())) {
            log.warn("reject download request: local endpoint disabled in storageType={}", properties.getStorageType());
            throw new ResponseStatusException(NOT_FOUND, "file endpoint disabled under current storage type");
        }
        if (!StringUtils.hasText(objectKey) || objectKey.contains("..") || objectKey.startsWith("/")) {
            log.warn("reject download request: invalid objectKey={}", objectKey);
            throw new ResponseStatusException(BAD_REQUEST, "invalid filename");
        }
        if (localFileStorageService.isEmpty()) {
            log.error("reject download request: local storage bean missing");
            throw new ResponseStatusException(NOT_FOUND, "local storage service not available");
        }

        Resource resource = localFileStorageService.get().load(objectKey);
        String contentType;
        try {
            if (resource instanceof FileSystemResource fsr) {
                contentType = java.nio.file.Files.probeContentType(fsr.getFile().toPath());
            } else {
                contentType = null;
            }
        } catch (IOException e) {
            contentType = null;
        }

        MediaType mediaType = contentType == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(contentType);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(objectKey).build().toString())
                .body(resource);
    }
}
