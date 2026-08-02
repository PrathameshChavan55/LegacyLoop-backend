package com.legacyloop.feed.service;

import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.feed.dto.request.CreatePostRequest;
import com.legacyloop.feed.dto.response.PostResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PostService {

    PostResponse create(CreatePostRequest request);

    PageResponse<PostResponse> feed(Pageable pageable);

    PageResponse<PostResponse> search(String query, Pageable pageable);

    PageResponse<PostResponse> byHashtag(String hashtag, Pageable pageable);

    List<PostResponse> trending();

    PostResponse getById(String postId);

    void delete(String postId);

    PostResponse setPinned(String postId, boolean pinned);

    PostResponse toggleLike(String postId);
}
