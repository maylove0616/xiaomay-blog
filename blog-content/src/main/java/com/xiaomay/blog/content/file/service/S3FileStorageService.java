package com.xiaomay.blog.content.file.service;

import com.xiaomay.blog.content.file.config.FileStorageProperties;
import com.xiaomay.blog.content.file.domain.StoredFile;
import com.xiaomay.blog.content.file.service.support.FileNameHelper;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.InputStream;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Service
@ConditionalOnProperty(prefix = "blog.file", name = "storage-type", havingValue = "s3")
public class S3FileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(S3FileStorageService.class);

    private final FileStorageProperties properties;
    private final MinioClient minioClient;

    public S3FileStorageService(FileStorageProperties properties) {
        this.properties = properties;
        FileStorageProperties.S3 s3 = properties.getS3();
        this.minioClient = MinioClient.builder()
                .endpoint(s3.getEndpoint())
                .credentials(s3.getAccessKey(), s3.getSecretKey())
                .build();
    }

    @PostConstruct
    public void initBucket() {
        FileStorageProperties.S3 s3 = properties.getS3();
        log.info("init s3 storage: endpoint={}, bucket={}", s3.getEndpoint(), s3.getBucket());
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(s3.getBucket()).build());
            if (!exists) {
                log.warn("s3 bucket not found, creating bucket={}", s3.getBucket());
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(s3.getBucket()).build());
            }
            log.info("s3 bucket ready: bucket={}", s3.getBucket());
        } catch (Exception e) {
            log.error("failed to init s3 bucket: bucket={}", s3.getBucket(), e);
            throw new IllegalStateException("failed to init s3 bucket: " + e.getMessage(), e);
        }
    }

    @Override
    public StoredFile store(MultipartFile file) {
        String objectKey = FileNameHelper.generateObjectKey(file.getOriginalFilename(), file.getContentType());
        FileStorageProperties.S3 s3 = properties.getS3();
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        log.debug("s3 store start: bucket={}, objectKey={}, size={}, contentType={}",
                s3.getBucket(), objectKey, file.getSize(), contentType);
        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(s3.getBucket())
                    .object(objectKey)
                    .stream(inputStream, file.getSize(), -1)
                    .contentType(contentType)
                    .build());
            String url = buildPublicUrl(objectKey);
            log.info("s3 store success: bucket={}, objectKey={}, url={}", s3.getBucket(), objectKey, url);
            return new StoredFile(objectKey, url, file.getSize(), contentType);
        } catch (Exception e) {
            log.error("s3 store failed: bucket={}, objectKey={}", s3.getBucket(), objectKey, e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "failed to upload file to s3");
        }
    }

    @Override
    public boolean delete(String objectKey) {
        FileStorageProperties.S3 s3 = properties.getS3();
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(s3.getBucket())
                    .object(objectKey)
                    .build());
            log.info("s3 delete success: bucket={}, objectKey={}", s3.getBucket(), objectKey);
            return true;
        } catch (Exception e) {
            log.error("s3 delete failed: bucket={}, objectKey={}", s3.getBucket(), objectKey, e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "failed to delete file from s3");
        }
    }

    private String buildPublicUrl(String objectKey) {
        FileStorageProperties.S3 s3 = properties.getS3();
        String base = s3.getPublicBaseUrl();
        if (base == null || base.isBlank()) {
            base = s3.getEndpoint() + "/" + s3.getBucket();
        }
        if (base.endsWith("/")) {
            return base + objectKey;
        }
        return base + "/" + objectKey;
    }
}
