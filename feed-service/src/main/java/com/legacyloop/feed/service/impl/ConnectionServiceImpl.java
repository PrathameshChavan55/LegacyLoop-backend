package com.legacyloop.feed.service.impl;

import com.legacyloop.common.dto.UserSummaryDto;
import com.legacyloop.common.exception.ConflictException;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.ForbiddenException;
import com.legacyloop.common.exception.ResourceNotFoundException;
import com.legacyloop.common.exception.ValidationException;
import com.legacyloop.common.security.SecurityContextUtil;
import com.legacyloop.feed.client.UserLookupService;
import com.legacyloop.feed.constant.FeedConstants;
import com.legacyloop.feed.document.Connection;
import com.legacyloop.feed.dto.response.ConnectionResponse;
import com.legacyloop.feed.repository.ConnectionRepository;
import com.legacyloop.feed.service.ConnectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConnectionServiceImpl implements ConnectionService {

    private final ConnectionRepository connectionRepository;
    private final UserLookupService userLookupService;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public List<ConnectionResponse> myConnections() {
        Long me = SecurityContextUtil.requireUserId();
        return hydrate(connectionRepository.findAllInvolving(me), me);
    }

    @Override
    public List<ConnectionResponse> pendingForMe() {
        Long me = SecurityContextUtil.requireUserId();
        List<Connection> waiting = connectionRepository.findAllInvolving(me).stream()
                // Only requests aimed AT me. My own outgoing ones are pending too, but there
                // is nothing for me to decide about them.
                .filter(connection -> Connection.PENDING.equals(connection.getStatus()))
                .filter(connection -> connection.getRecipientId().equals(me))
                .toList();
        return hydrate(waiting, me);
    }

    @Override
    public long pendingCount() {
        return connectionRepository.countByRecipientIdAndStatus(
                SecurityContextUtil.requireUserId(), Connection.PENDING);
    }

    @Override
    public ConnectionResponse sendRequest(Long recipientId) {
        Long me = SecurityContextUtil.requireUserId();

        if (recipientId == null) {
            throw new ValidationException("Who do you want to connect with?");
        }
        if (me.equals(recipientId)) {
            throw new ValidationException("You cannot connect with yourself");
        }

        UserSummaryDto recipient = userLookupService.getUser(recipientId);
        if (recipient == null || !recipient.active()) {
            throw new ResourceNotFoundException("User", "id", recipientId);
        }

        String pairKey = Connection.pairKey(me, recipientId);
        Connection existing = connectionRepository.findByPairKey(pairKey).orElse(null);

        if (existing != null) {
            switch (existing.getStatus()) {
                case Connection.ACCEPTED -> throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                        "You are already connected to " + recipient.fullName());
                case Connection.PENDING -> throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                        existing.getRequesterId().equals(me)
                                ? "You have already sent this request"
                                : recipient.fullName() + " has already sent you a request - accept it instead");
                // Rejected is not terminal. Reopening the same row keeps one record per pair
                // and lets the pair try again, which the .NET version made impossible.
                case Connection.REJECTED -> {
                    existing.setRequesterId(me);
                    existing.setRecipientId(recipientId);
                    existing.setStatus(Connection.PENDING);
                    existing.setRespondedAt(null);
                    Connection reopened = connectionRepository.save(existing);
                    notifyRecipient(reopened, me);
                    return toResponse(reopened, me, recipient);
                }
                default -> throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                        "This connection is in an unexpected state");
            }
        }

        Connection connection = Connection.builder()
                .pairKey(pairKey)
                .requesterId(me)
                .recipientId(recipientId)
                .status(Connection.PENDING)
                .build();

        Connection saved;
        try {
            saved = connectionRepository.save(connection);
        } catch (DuplicateKeyException ex) {
            // Both people pressed Connect at the same moment. The unique index on pairKey is
            // what makes that safe; this just turns the race into a readable message.
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "A request between you two already exists");
        }

        log.info("User {} sent a connection request to {}", me, recipientId);
        notifyRecipient(saved, me);
        return toResponse(saved, me, recipient);
    }

    @Override
    public ConnectionResponse accept(String connectionId) {
        Long me = SecurityContextUtil.requireUserId();
        Connection connection = load(connectionId);

        // Only the person the request was sent TO can accept it.
        if (!connection.getRecipientId().equals(me)) {
            throw new ForbiddenException(ErrorCode.ACCESS_DENIED,
                    "This request was not sent to you");
        }
        if (!Connection.PENDING.equals(connection.getStatus())) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "This request has already been answered");
        }

        connection.setStatus(Connection.ACCEPTED);
        connection.setRespondedAt(Instant.now());
        Connection saved = connectionRepository.save(connection);

        log.info("User {} accepted connection {}", me, connectionId);
        // Tell the requester their request landed, so their Network screen updates live.
        push(saved.getRequesterId(), saved, saved.getRequesterId());
        return toResponse(saved, me, userLookupService.getUser(saved.getRequesterId()));
    }

    @Override
    public ConnectionResponse reject(String connectionId) {
        Long me = SecurityContextUtil.requireUserId();
        Connection connection = load(connectionId);

        if (!connection.getRecipientId().equals(me)) {
            throw new ForbiddenException(ErrorCode.ACCESS_DENIED,
                    "This request was not sent to you");
        }
        if (!Connection.PENDING.equals(connection.getStatus())) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "This request has already been answered");
        }

        connection.setStatus(Connection.REJECTED);
        connection.setRespondedAt(Instant.now());
        Connection saved = connectionRepository.save(connection);

        // The requester is deliberately NOT notified. Being told you were turned down is
        // worse than quietly seeing the request stop being pending.
        log.info("User {} rejected connection {}", me, connectionId);
        return toResponse(saved, me, userLookupService.getUser(saved.getRequesterId()));
    }

    @Override
    public void withdraw(String connectionId) {
        Long me = SecurityContextUtil.requireUserId();
        Connection connection = load(connectionId);

        if (!connection.getRequesterId().equals(me)) {
            throw new ForbiddenException(ErrorCode.ACCESS_DENIED, "You did not send this request");
        }
        if (!Connection.PENDING.equals(connection.getStatus())) {
            throw new ConflictException(ErrorCode.VALIDATION_FAILED,
                    "This request has already been answered");
        }

        connectionRepository.delete(connection);
        log.info("User {} withdrew connection request {}", me, connectionId);
    }

    @Override
    public void remove(String connectionId) {
        Long me = SecurityContextUtil.requireUserId();
        Connection connection = load(connectionId);

        if (!connection.getRequesterId().equals(me) && !connection.getRecipientId().equals(me)) {
            throw new ForbiddenException(ErrorCode.ACCESS_DENIED, "This is not your connection");
        }
        connectionRepository.delete(connection);
        log.info("User {} removed connection {}", me, connectionId);
    }

    @Override
    public Set<Long> acceptedPeerIds() {
        Long me = SecurityContextUtil.requireUserId();
        return connectionRepository.findAcceptedFor(me).stream()
                .map(connection -> other(connection, me))
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isConnectedTo(Long otherUserId) {
        Long me = SecurityContextUtil.requireUserId();
        return connectionRepository.findByPairKey(Connection.pairKey(me, otherUserId))
                .map(Connection::isAccepted)
                .orElse(false);
    }

    /* ------------------------------------------------------------------ */

    private Connection load(String connectionId) {
        return connectionRepository.findById(connectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Connection", "id", connectionId));
    }

    private Long other(Connection connection, Long me) {
        return connection.getRequesterId().equals(me)
                ? connection.getRecipientId()
                : connection.getRequesterId();
    }

    /** One bulk user lookup for the whole list rather than one per row. */
    private List<ConnectionResponse> hydrate(List<Connection> connections, Long me) {
        if (connections.isEmpty()) {
            return List.of();
        }
        List<Long> otherIds = connections.stream().map(connection -> other(connection, me)).toList();
        Map<Long, UserSummaryDto> users = userLookupService.getUsers(otherIds);

        return connections.stream()
                .sorted(Comparator.comparing(Connection::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(connection -> toResponse(connection, me, users.get(other(connection, me))))
                .toList();
    }

    private ConnectionResponse toResponse(Connection connection, Long me, UserSummaryDto otherUser) {
        Long otherId = other(connection, me);
        return new ConnectionResponse(
                connection.getId(),
                connection.getStatus(),
                connection.getRequesterId().equals(me),
                otherUser != null ? otherUser : UserSummaryDto.unknown(otherId),
                connection.getCreatedAt(),
                connection.getRespondedAt());
    }

    private void notifyRecipient(Connection connection, Long me) {
        push(connection.getRecipientId(), connection, connection.getRecipientId());
    }

    /**
     * Live push so the other person's Network badge moves without a refresh. Failures are
     * swallowed: a connection that saved but did not push is a stale badge, not a lost record.
     */
    private void push(Long toUserId, Connection connection, Long viewerId) {
        try {
            messagingTemplate.convertAndSendToUser(String.valueOf(toUserId),
                    FeedConstants.QUEUE_CONNECTIONS,
                    toResponse(connection, viewerId,
                            userLookupService.getUser(other(connection, viewerId))));
        } catch (RuntimeException ex) {
            log.warn("Could not push connection update to user {}: {}", toUserId, ex.getMessage());
        }
    }
}
