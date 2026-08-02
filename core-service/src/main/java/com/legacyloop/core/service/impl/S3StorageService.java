package com.legacyloop.core.service.impl;

import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.FileUploadException;
import com.legacyloop.core.service.StorageService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.UUID;

/**
 * S3 in production; a local directory when {@code legacyloop.storage.local=true}.
 *
 * <p>The local mode is not laziness - it means the whole upload → parse → analyse pipeline
 * can be demoed without AWS credentials, which matters when the demo machine has no internet.</p>
 */
@Slf4j
@Service
public class S3StorageService implements StorageService {

    private final boolean local;
    private final String bucket;
    private final String region;
    private final String accessKey;
    private final String secretKey;
    private final Path localDir;
    private final int presignMinutes;

    private S3Client s3Client;
    private S3Presigner presigner;

    public S3StorageService(@Value("${legacyloop.storage.local:true}") boolean local,
                            @Value("${legacyloop.storage.bucket:legacyloop-media}") String bucket,
                            @Value("${legacyloop.storage.region:ap-south-1}") String region,
                            @Value("${legacyloop.storage.access-key:}") String accessKey,
                            @Value("${legacyloop.storage.secret-key:}") String secretKey,
                            @Value("${legacyloop.storage.local-dir:./uploads}") String localDir,
                            @Value("${legacyloop.storage.presign-minutes:15}") int presignMinutes) {
        this.local = local;
        this.bucket = bucket;
        this.region = region;
        this.accessKey = accessKey;
        this.secretKey = secretKey;
        this.localDir = Paths.get(localDir).toAbsolutePath().normalize();
        this.presignMinutes = presignMinutes;
    }

    @PostConstruct
    void init() {
        if (local) {
            try {
                Files.createDirectories(localDir);
                log.warn("Storage running in LOCAL mode at {} - switch legacyloop.storage.local=false "
                        + "and set AWS credentials for S3", localDir.toAbsolutePath());
            } catch (IOException ex) {
                throw new IllegalStateException("Cannot create local upload directory", ex);
            }
            return;
        }

        var credentials = (accessKey != null && !accessKey.isBlank())
                ? StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey))
                : DefaultCredentialsProvider.create();   // IAM role on EC2 - the better option

        this.s3Client = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(credentials)
                .build();
        this.presigner = S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(credentials)
                .build();
        log.info("S3 storage ready: bucket={} region={}", bucket, region);
    }

    @Override
    public String upload(MultipartFile file, String keyPrefix) {
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String sanitised = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String key = "%s/%s-%s".formatted(keyPrefix, UUID.randomUUID(), sanitised);

        try {
            if (local) {
                Path target = localDir.resolve(key);
                Files.createDirectories(target.getParent());
                /*
                 * Files.copy, NOT MultipartFile.transferTo.
                 *
                 * transferTo(File) resolves a RELATIVE destination against the servlet's
                 * multipart temp directory, not the working directory. localDir defaults to
                 * "./uploads", so createDirectories made the folder under the CWD while
                 * transferTo tried to write under the temp dir - FileNotFoundException,
                 * caught below as FILE_UPLOAD_FAILED, surfaced as a 500 on every upload.
                 */
                try (var in = file.getInputStream()) {
                    Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                }
                return key;
            }
            s3Client.putObject(PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(file.getContentType())
                            .contentLength(file.getSize())
                            .build(),
                    RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            return key;
        } catch (IOException | RuntimeException ex) {
            log.error("Upload failed for key {}", key, ex);
            throw new FileUploadException(ErrorCode.FILE_UPLOAD_FAILED,
                    "Could not store the file. Please retry.", ex);
        }
    }

    @Override
    public String presignedDownloadUrl(String s3Key) {
        if (local) {
            return "/api/v1/resumes/local/" + s3Key;
        }
        GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(presignMinutes))
                .getObjectRequest(builder -> builder.bucket(bucket).key(s3Key))
                .build();
        return presigner.presignGetObject(request).url().toString();
    }

    @Override
    public void delete(String s3Key) {
        try {
            if (local) {
                Files.deleteIfExists(localDir.resolve(s3Key));
                return;
            }
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(s3Key).build());
        } catch (IOException | RuntimeException ex) {
            // An orphaned object is not worth failing the user's request over.
            log.error("Could not delete stored object {}", s3Key, ex);
        }
    }

    /** Used by the local-mode download endpoint. */
    public Path localPath(String s3Key) {
        return localDir.resolve(s3Key);
    }

    public boolean isLocal() {
        return local;
    }
}
