package com.legacyloop.gateway.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legacyloop.common.constant.SecurityConstants;
import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.ErrorDetail;
import com.legacyloop.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * Makes the gateway speak the same error envelope as the services, so the frontend has
 * exactly one error shape to handle.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayErrorWriter {

    private final ObjectMapper objectMapper;

    public Mono<Void> write(ServerWebExchange exchange, ErrorCode errorCode) {
        return write(exchange, errorCode, errorCode.getDefaultMessage());
    }

    public Mono<Void> write(ServerWebExchange exchange, ErrorCode errorCode, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.valueOf(errorCode.getHttpStatus()));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String correlationId = exchange.getRequest().getHeaders()
                .getFirst(SecurityConstants.HEADER_CORRELATION_ID);

        ErrorDetail detail = new ErrorDetail(errorCode.getCode(), message,
                exchange.getRequest().getURI().getPath());
        ApiResponse<Void> body = new ApiResponse<>(false, null, message, detail,
                java.time.Instant.now(), correlationId);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (Exception ex) {
            log.error("Could not serialise gateway error response", ex);
            bytes = ("{\"success\":false,\"message\":\"" + errorCode.getCode() + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}
