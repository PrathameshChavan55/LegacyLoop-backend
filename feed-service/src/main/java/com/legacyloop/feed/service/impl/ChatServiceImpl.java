package com.legacyloop.feed.service.impl;

import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.common.dto.UserSummaryDto;
import com.legacyloop.common.exception.ValidationException;
import com.legacyloop.common.security.SecurityContextUtil;
import com.legacyloop.feed.client.UserLookupService;
import com.legacyloop.feed.constant.FeedConstants;
import com.legacyloop.feed.document.ChatMessage;
import com.legacyloop.feed.dto.request.SendMessageRequest;
import com.legacyloop.feed.dto.response.ChatMessageResponse;
import com.legacyloop.feed.dto.response.ConversationResponse;
import com.legacyloop.feed.mapper.FeedMapper;
import com.legacyloop.feed.repository.ChatMessageRepository;
import com.legacyloop.feed.service.ChatService;
import com.legacyloop.feed.service.ConnectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** SRS REQ-8.1 / REQ-8.2: live delivery over STOMP, history persisted in MongoDB. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final ConnectionService connectionService;
    private final UserLookupService userLookupService;
    private final SimpMessagingTemplate messagingTemplate;
    private final FeedMapper mapper;

    /**
     * Both participants derive the same key from the sorted pair, so no conversation table
     * is needed and there is exactly one thread per pair.
     */
    public static String conversationId(Long a, Long b) {
        return a < b ? a + ":" + b : b + ":" + a;
    }

    @Override
    public ChatMessageResponse send(Long senderId, SendMessageRequest request) {
        if (senderId.equals(request.recipientId())) {
            throw new ValidationException("You cannot message yourself");
        }

        boolean hasText = StringUtils.hasText(request.content());
        boolean hasAttachment = StringUtils.hasText(request.attachmentKey());
        if (!hasText && !hasAttachment) {
            throw new ValidationException("Write something or attach a file");
        }

        /*
         * You must be connected to message someone.
         *
         * The .NET ChatHub did not check this, which meant anyone who could guess a user id
         * could message a stranger. Making it a precondition is also what makes the
         * connection request meaningful - otherwise accepting one changes nothing.
         */
        if (!connectionService.isConnectedTo(request.recipientId())) {
            throw new ValidationException(
                    "You can only message people you are connected to. Send a request first.");
        }

        ChatMessage saved = chatMessageRepository.save(ChatMessage.builder()
                .conversationId(conversationId(senderId, request.recipientId()))
                .senderId(senderId)
                .recipientId(request.recipientId())
                .content(hasText ? request.content().trim() : null)
                .attachmentKey(hasAttachment ? request.attachmentKey() : null)
                .attachmentName(request.attachmentName())
                .attachmentType(request.attachmentType())
                .attachmentSize(request.attachmentSize())
                .read(false)
                .build());

        ChatMessageResponse response = mapper.toResponse(saved);

        // Push to the recipient, and echo to the sender so their other tabs stay in sync.
        messagingTemplate.convertAndSendToUser(String.valueOf(request.recipientId()),
                FeedConstants.QUEUE_MESSAGES, response);
        messagingTemplate.convertAndSendToUser(String.valueOf(senderId),
                FeedConstants.QUEUE_MESSAGES, response);

        return response;
    }

    @Override
    public PageResponse<ChatMessageResponse> history(Long otherUserId, Pageable pageable) {
        Long userId = SecurityContextUtil.requireUserId();
        Page<ChatMessage> page = chatMessageRepository.findByConversationIdOrderBySentAtDesc(
                conversationId(userId, otherUserId), pageable);

        // Opening the thread clears the unread flags on what you just read.
        List<ChatMessage> toMark = page.getContent().stream()
                .filter(message -> !message.isRead() && message.getRecipientId().equals(userId))
                .peek(message -> message.setRead(true))
                .toList();
        if (!toMark.isEmpty()) {
            chatMessageRepository.saveAll(toMark);
        }

        return PageResponse.of(page.getContent().stream().map(mapper::toResponse).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    public List<ConversationResponse> conversations() {
        Long me = SecurityContextUtil.requireUserId();

        List<ChatMessage> all = chatMessageRepository.findAllInvolving(
                me, Sort.by(Sort.Direction.DESC, "sentAt"));

        // Newest-first input, so the first message seen for a pair IS the latest one.
        Map<Long, ChatMessage> latestByPeer = new LinkedHashMap<>();
        Map<Long, Long> unreadByPeer = new LinkedHashMap<>();

        for (ChatMessage message : all) {
            Long peer = message.getSenderId().equals(me)
                    ? message.getRecipientId()
                    : message.getSenderId();
            latestByPeer.putIfAbsent(peer, message);
            if (!message.isRead() && message.getRecipientId().equals(me)) {
                unreadByPeer.merge(peer, 1L, Long::sum);
            }
        }

        // Everyone you are connected to appears in the list, even with no messages yet -
        // otherwise a new connection has nowhere to be clicked from.
        Set<Long> peers = connectionService.acceptedPeerIds();
        List<Long> allPeers = new ArrayList<>(latestByPeer.keySet());
        peers.stream().filter(peer -> !latestByPeer.containsKey(peer)).forEach(allPeers::add);

        if (allPeers.isEmpty()) {
            return List.of();
        }
        Map<Long, UserSummaryDto> users = userLookupService.getUsers(allPeers);

        return allPeers.stream()
                .map(peer -> {
                    ChatMessage latest = latestByPeer.get(peer);
                    return new ConversationResponse(
                            conversationId(me, peer),
                            users.getOrDefault(peer, UserSummaryDto.unknown(peer)),
                            latest == null ? null : preview(latest),
                            latest == null ? null : latest.getSenderId(),
                            latest == null ? null : latest.getSentAt(),
                            unreadByPeer.getOrDefault(peer, 0L),
                            peers.contains(peer));
                })
                // Threads with messages first, newest at the top; never-messaged connections last.
                .sorted(Comparator.comparing(ConversationResponse::lastMessageAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    /** A file-only message has no text, so the list shows what was sent instead. */
    private String preview(ChatMessage message) {
        if (StringUtils.hasText(message.getContent())) {
            return message.getContent();
        }
        return message.getAttachmentName() == null ? "Attachment" : message.getAttachmentName();
    }

    @Override
    public long unreadCount() {
        return chatMessageRepository.countByRecipientIdAndReadFalse(
                SecurityContextUtil.requireUserId());
    }
}
