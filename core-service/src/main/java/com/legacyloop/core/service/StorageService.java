package com.legacyloop.core.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    String upload(MultipartFile file, String keyPrefix);

    /** Time-limited URL so resumes are never world-readable. */
    String presignedDownloadUrl(String s3Key);

    void delete(String s3Key);
}
