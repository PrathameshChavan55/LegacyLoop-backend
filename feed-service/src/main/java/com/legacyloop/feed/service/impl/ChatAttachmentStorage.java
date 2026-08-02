package com.legacyloop.feed.service.impl;

import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.FileUploadException;
import com.legacyloop.feed.constant.FeedConstants;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.UUID;

/**
 * Local disk storage for chat attachments - notes, slides, screenshots.
 *
 * <p>Deliberately separate from core-service's S3StorageService rather than shared. Sharing
 * it would mean feed-service calling core-service on every upload, which puts a synchronous
 * hop in the middle of sending a message. Attachments are small and few; a directory is the
 * right size of solution. Swapping in S3 later means changing this one class.</p>
 */
@Slf4j
@Service
public class ChatAttachmentStorage {

    private final Path root;

    public ChatAttachmentStorage(
            @Value("${legacyloop.chat.attachment-dir:./uploads/chat}") String directory) {
        // Absolute, so the directory that gets created and the file that gets written are
        // definitely the same place regardless of how the service was launched.
        this.root = Paths.get(directory).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() {
        try {
            Files.createDirectories(root);
            log.info("Chat attachments stored at {}", root);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot create the chat attachment directory", ex);
        }
    }

    /** Validates, stores, and returns the key the message will carry. */
    public String store(MultipartFile file, Long senderId) {
        if (file == null || file.isEmpty()) {
            throw new FileUploadException(ErrorCode.VALIDATION_FAILED, "No file was uploaded");
        }
        if (file.getSize() > FeedConstants.MAX_ATTACHMENT_BYTES) {
            throw new FileUploadException(ErrorCode.FILE_TOO_LARGE,
                    "Attachments must be under 10 MB");
        }
        boolean allowed = Arrays.stream(FeedConstants.ALLOWED_ATTACHMENT_TYPES)
                .anyMatch(type -> type.equalsIgnoreCase(file.getContentType()));
        if (!allowed) {
            throw new FileUploadException(ErrorCode.UNSUPPORTED_FILE_TYPE,
                    "You can send PDFs and images");
        }

        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        // The uploader picks the filename, so it is never trusted as a path component.
        String safe = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String key = "%d/%s-%s".formatted(senderId, UUID.randomUUID(), safe);

        try {
            Path target = root.resolve(key).normalize();
            if (!target.startsWith(root)) {
                throw new FileUploadException(ErrorCode.VALIDATION_FAILED, "Invalid file name");
            }
            Files.createDirectories(target.getParent());
            try (var in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return key;
        } catch (IOException ex) {
            log.error("Could not store chat attachment {}", key, ex);
            throw new FileUploadException(ErrorCode.FILE_UPLOAD_FAILED,
                    "Could not store the file. Please retry.", ex);
        }
    }

    /** Resolves a key to a path, refusing anything that escapes the root. */
    public Path resolve(String key) {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw new FileUploadException(ErrorCode.VALIDATION_FAILED, "Invalid attachment key");
        }
        return target;
    }
}
