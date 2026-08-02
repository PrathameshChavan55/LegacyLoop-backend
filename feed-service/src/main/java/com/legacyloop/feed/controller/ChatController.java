package com.legacyloop.feed.controller;

import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.common.security.SecurityContextUtil;
import com.legacyloop.feed.dto.request.SendMessageRequest;
import com.legacyloop.feed.dto.response.ChatMessageResponse;
import com.legacyloop.feed.dto.response.ConversationResponse;
import com.legacyloop.feed.service.ChatService;
import com.legacyloop.feed.service.impl.ChatAttachmentStorage;
import com.legacyloop.feed.websocket.StompPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Direct messaging with PDF and image attachments (SRS 3.8)")
public class ChatController {

    private final ChatService chatService;
    private final ChatAttachmentStorage attachmentStorage;

    /**
     * Live path: the browser sends to /app/chat.send. The sender id comes from the STOMP
     * principal, never from the payload - otherwise anyone could impersonate anyone.
     */
    @MessageMapping("/chat.send")
    public void sendOverSocket(@Payload SendMessageRequest request, Principal principal) {
        if (!(principal instanceof StompPrincipal stompPrincipal)) {
            log.warn("Dropping socket message with no authenticated principal");
            return;
        }
        chatService.send(stompPrincipal.userId(), request);
    }

    @PostMapping("/messages")
    @Operation(summary = "Send a message over REST",
            description = "Fallback for clients that cannot hold a socket open")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> send(
            @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                chatService.send(SecurityContextUtil.requireUserId(), request)));
    }

    @GetMapping("/conversations")
    @Operation(summary = "Your message list",
            description = "One row per person, newest first. Connections with no messages "
                    + "yet are included so a new connection can be opened.")
    public ResponseEntity<ApiResponse<List<ConversationResponse>>> conversations() {
        return ResponseEntity.ok(ApiResponse.success(chatService.conversations()));
    }

    @GetMapping("/conversations/{otherUserId}")
    @Operation(summary = "Conversation history", description = "Also marks the thread as read")
    public ResponseEntity<ApiResponse<PageResponse<ChatMessageResponse>>> history(
            @PathVariable Long otherUserId, @PageableDefault(size = 30) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(chatService.history(otherUserId, pageable)));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Unread message count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unread() {
        return ResponseEntity.ok(ApiResponse.success(Map.of("unread", chatService.unreadCount())));
    }

    /**
     * Two steps on purpose: upload, then send the returned key with the message.
     *
     * <p>One combined multipart endpoint would mean the file uploads again on every retry of
     * a message that failed for an unrelated reason, and it could not be sent over the
     * socket at all.</p>
     */
    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a PDF or image to attach",
            description = "Returns the key to pass as attachmentKey on the message")
    public ResponseEntity<ApiResponse<Map<String, Object>>> upload(
            @RequestParam("file") MultipartFile file) {
        Long userId = SecurityContextUtil.requireUserId();
        String key = attachmentStorage.store(file, userId);

        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "attachmentKey", key,
                "attachmentName", file.getOriginalFilename() == null ? "file" : file.getOriginalFilename(),
                "attachmentType", file.getContentType() == null ? "application/octet-stream" : file.getContentType(),
                "attachmentSize", file.getSize()), "File ready to send"));
    }

    @GetMapping("/attachments/**")
    @Operation(summary = "Download an attachment")
    public ResponseEntity<Resource> download(jakarta.servlet.http.HttpServletRequest request) {
        String key = request.getRequestURI().split("/api/v1/chat/attachments/")[1];
        FileSystemResource resource = new FileSystemResource(attachmentStorage.resolve(key));
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                // inline so a PDF or image opens in the browser rather than downloading
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
