package com.legacyloop.feed.controller;

import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.feed.dto.request.CreateCommentRequest;
import com.legacyloop.feed.dto.response.CommentResponse;
import com.legacyloop.feed.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/comments")
@RequiredArgsConstructor
@Tag(name = "Comments", description = "Threaded comments and replies")
public class CommentController {

    private final CommentService commentService;

    @PostMapping("/posts/{postId}")
    @Operation(summary = "Comment on a post, or reply to a comment")
    public ResponseEntity<ApiResponse<CommentResponse>> create(
            @PathVariable String postId, @Valid @RequestBody CreateCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(commentService.create(postId, request), "Comment added"));
    }

    @GetMapping("/posts/{postId}")
    @Operation(summary = "Comments on a post, with their replies nested")
    public ResponseEntity<ApiResponse<PageResponse<CommentResponse>>> forPost(
            @PathVariable String postId, @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(commentService.forPost(postId, pageable)));
    }

    @DeleteMapping("/{commentId}")
    @Operation(summary = "Delete a comment")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String commentId) {
        commentService.delete(commentId);
        return ResponseEntity.ok(ApiResponse.message("Comment deleted"));
    }
}
