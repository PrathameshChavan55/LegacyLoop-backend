package com.legacyloop.feed.controller;

import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.feed.dto.response.ConnectionResponse;
import com.legacyloop.feed.service.ConnectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Connection requests. Every endpoint acts as the signed-in user - no id is ever taken from
 * the payload, which is what stops one person accepting another person's requests.
 */
@RestController
@RequestMapping("/api/v1/connections")
@RequiredArgsConstructor
@Tag(name = "Connections", description = "Send, accept and manage connection requests")
public class ConnectionController {

    private final ConnectionService connectionService;

    @GetMapping
    @Operation(summary = "Everyone you are connected to or have a request with")
    public ResponseEntity<ApiResponse<List<ConnectionResponse>>> mine() {
        return ResponseEntity.ok(ApiResponse.success(connectionService.myConnections()));
    }

    @GetMapping("/pending")
    @Operation(summary = "Requests waiting on your decision")
    public ResponseEntity<ApiResponse<List<ConnectionResponse>>> pending() {
        return ResponseEntity.ok(ApiResponse.success(connectionService.pendingForMe()));
    }

    @GetMapping("/pending-count")
    @Operation(summary = "Badge count for the Network tab")
    public ResponseEntity<ApiResponse<Map<String, Long>>> pendingCount() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("pendingCount", connectionService.pendingCount())));
    }

    @GetMapping("/peers")
    @Operation(summary = "Ids of everyone you are connected to",
            description = "Lets a directory listing badge each row without one call per row")
    public ResponseEntity<ApiResponse<Set<Long>>> peers() {
        return ResponseEntity.ok(ApiResponse.success(connectionService.acceptedPeerIds()));
    }

    @PostMapping("/request/{recipientId}")
    @Operation(summary = "Send a connection request")
    public ResponseEntity<ApiResponse<ConnectionResponse>> send(@PathVariable Long recipientId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                connectionService.sendRequest(recipientId), "Request sent"));
    }

    @PostMapping("/{connectionId}/accept")
    @Operation(summary = "Accept a request sent to you")
    public ResponseEntity<ApiResponse<ConnectionResponse>> accept(@PathVariable String connectionId) {
        return ResponseEntity.ok(ApiResponse.success(
                connectionService.accept(connectionId), "You are now connected"));
    }

    @PostMapping("/{connectionId}/reject")
    @Operation(summary = "Ignore a request sent to you",
            description = "The other person is not told. They can send again later.")
    public ResponseEntity<ApiResponse<ConnectionResponse>> reject(@PathVariable String connectionId) {
        return ResponseEntity.ok(ApiResponse.success(
                connectionService.reject(connectionId), "Request ignored"));
    }

    @DeleteMapping("/{connectionId}/withdraw")
    @Operation(summary = "Take back a request you sent")
    public ResponseEntity<ApiResponse<Void>> withdraw(@PathVariable String connectionId) {
        connectionService.withdraw(connectionId);
        return ResponseEntity.ok(ApiResponse.message("Request withdrawn"));
    }

    @DeleteMapping("/{connectionId}")
    @Operation(summary = "Remove a connection")
    public ResponseEntity<ApiResponse<Void>> remove(@PathVariable String connectionId) {
        connectionService.remove(connectionId);
        return ResponseEntity.ok(ApiResponse.message("Connection removed"));
    }
}
