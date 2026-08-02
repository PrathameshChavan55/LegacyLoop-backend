package com.legacyloop.feed.service;

import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.common.event.NotificationDispatchEvent;
import com.legacyloop.feed.dto.response.NotificationResponse;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    /** Persists then pushes over STOMP. Called by the RabbitMQ consumer. */
    void dispatch(NotificationDispatchEvent event);

    PageResponse<NotificationResponse> mine(Pageable pageable);

    long unreadCount();

    void markRead(String notificationId);

    void markAllRead();
}
