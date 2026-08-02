package com.legacyloop.feed.service;

import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.feed.dto.request.CreateCommentRequest;
import com.legacyloop.feed.dto.response.CommentResponse;
import org.springframework.data.domain.Pageable;

public interface CommentService {

    CommentResponse create(String postId, CreateCommentRequest request);

    PageResponse<CommentResponse> forPost(String postId, Pageable pageable);

    void delete(String commentId);
}
