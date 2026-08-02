package com.legacyloop.feed.controller;

import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.feed.dto.response.NotificationResponse;
import com.legacyloop.feed.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Live over /user/queue/notifications, history over REST")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Your notifications")
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> mine(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.mine(pageable)));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Unread badge count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("unread", notificationService.unreadCount())));
    }

    @PatchMapping("/{notificationId}/read")
    @Operation(summary = "Mark one as read")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable String notificationId) {
        notificationService.markRead(notificationId);
        return ResponseEntity.ok(ApiResponse.message("Marked read"));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Mark everything as read")
    public ResponseEntity<ApiResponse<Void>> markAllRead() {
        notificationService.markAllRead();
        return ResponseEntity.ok(ApiResponse.message("All notifications marked read"));
    }
}
