package com.legacyloop.feed.websocket;

import com.legacyloop.common.constant.SecurityConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * A WebSocket handshake carries no Authorization header from the browser, so the SPA sends
 * the token in the STOMP CONNECT frame. This is the only place feed-service verifies a JWT
 * itself - every HTTP route trusts the gateway headers instead.
 */
@Slf4j
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private final SecretKey key;

    public StompAuthChannelInterceptor(@Value("${legacyloop.jwt.secret}") String secret) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 64) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 64 bytes");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null || !StompCommand.CONNECT.equals(accessor.getCommand())) {
            return message;
        }

        String token = firstHeader(accessor, SecurityConstants.AUTH_HEADER);
        if (token == null) {
            token = firstHeader(accessor, "token");
        }
        if (token != null && token.startsWith(SecurityConstants.BEARER_PREFIX)) {
            token = token.substring(SecurityConstants.BEARER_PREFIX.length());
        }

        if (token == null || token.isBlank()) {
            log.warn("Rejecting STOMP CONNECT with no token");
            throw new IllegalArgumentException("Missing authentication token");
        }

        try {
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            Long userId = Long.valueOf(claims.getSubject());
            accessor.setUser(new StompPrincipal(String.valueOf(userId), userId));
            log.debug("STOMP session opened for user {}", userId);
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Rejecting STOMP CONNECT: {}", ex.getMessage());
            throw new IllegalArgumentException("Invalid authentication token");
        }
        return message;
    }

    private String firstHeader(StompHeaderAccessor accessor, String name) {
        var values = accessor.getNativeHeader(name);
        return (values == null || values.isEmpty()) ? null : values.get(0);
    }
}
