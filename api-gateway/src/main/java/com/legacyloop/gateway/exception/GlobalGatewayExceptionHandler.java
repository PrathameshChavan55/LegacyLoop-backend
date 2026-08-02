package com.legacyloop.gateway.exception;

import com.legacyloop.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.util.concurrent.TimeoutException;

/** Anything that escapes a filter or a route still comes back as the standard envelope. */
@Slf4j
@Order(-2)
@Component
@RequiredArgsConstructor
public class GlobalGatewayExceptionHandler implements WebExceptionHandler {

    private final GatewayErrorWriter errorWriter;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }
        String path = exchange.getRequest().getURI().getPath();

        if (ex instanceof ConnectException || ex instanceof TimeoutException) {
            log.error("Downstream unreachable for {}", path, ex);
            return errorWriter.write(exchange, ErrorCode.SERVICE_UNAVAILABLE);
        }
        if (ex instanceof ResponseStatusException rse) {
            int status = rse.getStatusCode().value();
            if (status == 404) {
                return errorWriter.write(exchange, ErrorCode.RESOURCE_NOT_FOUND, "No route for " + path);
            }
            if (status == 429) {
                return errorWriter.write(exchange, ErrorCode.RATE_LIMIT_EXCEEDED);
            }
            if (status == 503) {
                return errorWriter.write(exchange, ErrorCode.SERVICE_UNAVAILABLE);
            }
        }
        log.error("Unhandled gateway error at {}", path, ex);
        return errorWriter.write(exchange, ErrorCode.INTERNAL_ERROR);
    }
}
