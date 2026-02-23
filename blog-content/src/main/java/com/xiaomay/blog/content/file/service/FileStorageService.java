package com.xiaomay.blog.content.file.service;

import com.xiaomay.blog.content.file.domain.StoredFile;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    StoredFile store(MultipartFile file);

    boolean delete(String objectKey);
}
