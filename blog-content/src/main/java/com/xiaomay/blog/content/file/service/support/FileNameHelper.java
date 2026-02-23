package com.xiaomay.blog.content.file.service.support;

import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

public final class FileNameHelper {

    private FileNameHelper() {
    }

    public static String generateObjectKey(String originalFilename, String contentType) {
        String folder = contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("image/")
                ? "images"
                : "attachments";
        LocalDate now = LocalDate.now();
        String extension = getExtension(originalFilename);
        String random = UUID.randomUUID().toString().replace("-", "");
        return "%s/%d/%02d/%02d/%s%s".formatted(folder, now.getYear(), now.getMonthValue(), now.getDayOfMonth(), random, extension);
    }

    public static String getExtension(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            return "";
        }
        int idx = originalFilename.lastIndexOf('.');
        if (idx < 0 || idx == originalFilename.length() - 1) {
            return "";
        }
        String raw = originalFilename.substring(idx).toLowerCase(Locale.ROOT);
        if (raw.length() > 10) {
            return "";
        }
        return raw.replaceAll("[^.a-z0-9]", "");
    }
}
