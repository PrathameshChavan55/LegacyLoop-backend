package com.legacyloop.feed.service.impl;

import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.common.event.NotificationDispatchEvent;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.ForbiddenException;
import com.legacyloop.common.exception.ResourceNotFoundException;
import com.legacyloop.common.security.SecurityContextUtil;
import com.legacyloop.feed.constant.FeedConstants;
import com.legacyloop.feed.document.Notification;
import com.legacyloop.feed.dto.response.NotificationResponse;
import com.legacyloop.feed.mapper.FeedMapper;
import com.legacyloop.feed.repository.NotificationRepository;
import com.legacyloop.feed.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * The single exit point for every user-facing notification on the platform. Core and payment
 * publish to RabbitMQ; this persists the record and pushes it down the socket.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final FeedMapper mapper;

    @Override
    public void dispatch(NotificationDispatchEvent event) {
        if (event.recipientUserId() == null) {
            // A broadcast (e.g. "new job posted") - no per-user row, just a live push.
            messagingTemplate.convertAndSend(FeedConstants.TOPIC_FEED, event);
            return;
        }

        Notification saved = notificationRepository.save(Notification.builder()
                .recipientUserId(event.recipientUserId())
                .type(event.type())
                .title(event.title())
                .body(event.body())
                .actionUrl(event.actionUrl())
                .metadata(event.metadata())
                .read(false)
                .build());

        NotificationResponse response = mapper.toResponse(saved);

        // Spring appends the user's session automatically, so the destination the browser
        // subscribes to is /user/queue/notifications.
        messagingTemplate.convertAndSendToUser(String.valueOf(event.recipientUserId()),
                FeedConstants.QUEUE_NOTIFICATIONS, response);

        log.debug("Notified user {} ({})", event.recipientUserId(), event.type());
    }

    @Override
    public PageResponse<NotificationResponse> mine(Pageable pageable) {
        Long userId = SecurityContextUtil.requireUserId();
        Page<Notification> page = notificationRepository
                .findByRecipientUserIdOrderByCreatedAtDesc(userId, pageable);

        List<NotificationResponse> content = page.getContent().stream()
                .map(mapper::toResponse).toList();
        return PageResponse.of(content, page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    public long unreadCount() {
        return notificationRepository.countByRecipientUserIdAndReadFalse(
                SecurityContextUtil.requireUserId());
    }

    @Override
    public void markRead(String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", notificationId));

        if (!notification.getRecipientUserId().equals(SecurityContextUtil.requireUserId())) {
            throw new ForbiddenException(ErrorCode.NOT_RESOURCE_OWNER);
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Override
    public void markAllRead() {
        Long userId = SecurityContextUtil.requireUserId();
        List<Notification> unread = notificationRepository
                .findByRecipientUserIdOrderByCreatedAtDesc(userId, Pageable.unpaged())
                .getContent().stream()
                .filter(notification -> !notification.isRead())
                .peek(notification -> notification.setRead(true))
                .toList();
        notificationRepository.saveAll(unread);
        log.debug("Marked {} notifications read for user {}", unread.size(), userId);
    }
}
