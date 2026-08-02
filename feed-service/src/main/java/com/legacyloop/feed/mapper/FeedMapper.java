package com.legacyloop.feed.mapper;

import com.legacyloop.feed.document.ChatMessage;
import com.legacyloop.feed.document.Comment;
import com.legacyloop.feed.document.Notification;
import com.legacyloop.feed.document.Post;
import com.legacyloop.feed.dto.response.ChatMessageResponse;
import com.legacyloop.feed.dto.response.CommentResponse;
import com.legacyloop.feed.dto.response.NotificationResponse;
import com.legacyloop.feed.dto.response.PostResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FeedMapper {

    public PostResponse toResponse(Post post) {
        if (post == null) {
            return null;
        }
        return new PostResponse(post.getId(), post.getAuthorId(), null, post.getContent(),
                post.getMediaUrls(), post.getHashtags(), post.getType(), post.isPinned(),
                post.getLikeCount(), post.getCommentCount(), false, post.getCreatedAt());
    }

    public CommentResponse toResponse(Comment comment) {
        if (comment == null) {
            return null;
        }
        return new CommentResponse(comment.getId(), comment.getPostId(), comment.getParentCommentId(),
                comment.getAuthorId(), null, comment.getContent(), List.of(), comment.getCreatedAt());
    }

    public NotificationResponse toResponse(Notification notification) {
        if (notification == null) {
            return null;
        }
        return new NotificationResponse(notification.getId(), notification.getType(),
                notification.getTitle(), notification.getBody(), notification.getActionUrl(),
                notification.getMetadata(), notification.isRead(), notification.getCreatedAt());
    }

    /**
     * The attachment URL is built here rather than stored, so the download route can change
     * without rewriting every historical message.
     */
    public ChatMessageResponse toResponse(ChatMessage message) {
        if (message == null) {
            return null;
        }
        String attachmentUrl = message.getAttachmentKey() == null
                ? null
                : "/api/v1/chat/attachments/" + message.getAttachmentKey();

        return new ChatMessageResponse(message.getId(), message.getConversationId(),
                message.getSenderId(), message.getRecipientId(), message.getContent(),
                attachmentUrl, message.getAttachmentName(), message.getAttachmentType(),
                message.getAttachmentSize(), message.isRead(), message.getSentAt());
    }
}
