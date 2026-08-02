package com.legacyloop.feed.controller;

import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.feed.dto.request.CreatePostRequest;
import com.legacyloop.feed.dto.response.PostResponse;
import com.legacyloop.feed.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
@Tag(name = "Feed", description = "LinkedIn-style activity feed (SRS 3.2)")
public class PostController {

    private final PostService postService;

    @PostMapping
    @Operation(summary = "Create a post",
            description = "Set announcement/pinned only as a placement head (SRS REQ-2.4)")
    public ResponseEntity<ApiResponse<PostResponse>> create(@Valid @RequestBody CreatePostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(postService.create(request), "Posted"));
    }

    @GetMapping
    @Operation(summary = "The main feed",
            description = "Pinned announcements first, then newest. Drives infinite scroll (REQ-2.2)")
    public ResponseEntity<ApiResponse<PageResponse<PostResponse>>> feed(
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(postService.feed(pageable)));
    }

    @GetMapping("/search")
    @Operation(summary = "Full-text search across posts")
    public ResponseEntity<ApiResponse<PageResponse<PostResponse>>> search(
            @RequestParam String q, @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(postService.search(q, pageable)));
    }

    @GetMapping("/hashtag/{tag}")
    @Operation(summary = "Posts carrying a hashtag")
    public ResponseEntity<ApiResponse<PageResponse<PostResponse>>> byHashtag(
            @PathVariable String tag, @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(postService.byHashtag(tag, pageable)));
    }

    @GetMapping("/trending")
    @Operation(summary = "Most-engaged posts of the last week")
    public ResponseEntity<ApiResponse<List<PostResponse>>> trending() {
        return ResponseEntity.ok(ApiResponse.success(postService.trending()));
    }

    @GetMapping("/{postId}")
    @Operation(summary = "A single post")
    public ResponseEntity<ApiResponse<PostResponse>> byId(@PathVariable String postId) {
        return ResponseEntity.ok(ApiResponse.success(postService.getById(postId)));
    }

    @PostMapping("/{postId}/like")
    @Operation(summary = "Like or unlike", description = "Idempotent - a double tap cannot double count")
    public ResponseEntity<ApiResponse<PostResponse>> toggleLike(@PathVariable String postId) {
        return ResponseEntity.ok(ApiResponse.success(postService.toggleLike(postId)));
    }

    @PatchMapping("/{postId}/pin")
    @Operation(summary = "Pin or unpin an announcement")
    public ResponseEntity<ApiResponse<PostResponse>> pin(@PathVariable String postId,
                                                          @RequestParam(defaultValue = "true") boolean pinned) {
        return ResponseEntity.ok(ApiResponse.success(postService.setPinned(postId, pinned),
                pinned ? "Pinned to the top of the feed" : "Unpinned"));
    }

    @DeleteMapping("/{postId}")
    @Operation(summary = "Delete a post")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String postId) {
        postService.delete(postId);
        return ResponseEntity.ok(ApiResponse.message("Post deleted"));
    }
}
