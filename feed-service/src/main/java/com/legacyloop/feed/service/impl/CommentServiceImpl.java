package com.legacyloop.feed.service.impl;

import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.common.dto.UserSummaryDto;
import com.legacyloop.common.enums.Role;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.ForbiddenException;
import com.legacyloop.common.exception.ResourceNotFoundException;
import com.legacyloop.common.security.AuthenticatedUser;
import com.legacyloop.common.security.SecurityContextUtil;
import com.legacyloop.feed.client.UserLookupService;
import com.legacyloop.feed.document.Comment;
import com.legacyloop.feed.document.Post;
import com.legacyloop.feed.dto.request.CreateCommentRequest;
import com.legacyloop.feed.dto.response.CommentResponse;
import com.legacyloop.feed.mapper.FeedMapper;
import com.legacyloop.feed.repository.CommentRepository;
import com.legacyloop.feed.repository.PostRepository;
import com.legacyloop.feed.service.CommentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserLookupService userLookupService;
    private final FeedMapper mapper;

    @Override
    public CommentResponse create(String postId, CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Post", "id", postId));

        if (request.parentCommentId() != null
                && !commentRepository.existsById(request.parentCommentId())) {
            throw new ResourceNotFoundException("Comment", "id", request.parentCommentId());
        }

        Long userId = SecurityContextUtil.requireUserId();
        Comment comment = commentRepository.save(Comment.builder()
                .postId(postId)
                .parentCommentId(request.parentCommentId())
                .authorId(userId)
                .content(request.content().trim())
                .deleted(false)
                .build());

        post.setCommentCount((int) commentRepository.countByPostIdAndDeletedFalse(postId));
        postRepository.save(post);

        return mapper.toResponse(comment).withAuthor(userLookupService.getUser(userId));
    }

    /**
     * Two queries total: one page of top-level comments, one for all their replies. Fetching
     * replies per comment would be N+1 in a loop.
     */
    @Override
    public PageResponse<CommentResponse> forPost(String postId, Pageable pageable) {
        Page<Comment> topLevel = commentRepository
                .findByPostIdAndParentCommentIdIsNullAndDeletedFalseOrderByCreatedAtAsc(postId, pageable);

        List<String> parentIds = topLevel.getContent().stream().map(Comment::getId).toList();
        List<Comment> replies = parentIds.isEmpty() ? List.of()
                : commentRepository.findByParentCommentIdInAndDeletedFalseOrderByCreatedAtAsc(parentIds);

        Map<Long, UserSummaryDto> authors = userLookupService.getUsers(
                Stream.concat(topLevel.getContent().stream(), replies.stream())
                        .map(Comment::getAuthorId).toList());

        Map<String, List<CommentResponse>> repliesByParent = new LinkedHashMap<>();
        for (Comment reply : replies) {
            repliesByParent.computeIfAbsent(reply.getParentCommentId(), key -> new ArrayList<>())
                    .add(mapper.toResponse(reply).withAuthor(authors.get(reply.getAuthorId())));
        }

        List<CommentResponse> content = topLevel.getContent().stream()
                .map(comment -> mapper.toResponse(comment)
                        .withAuthor(authors.get(comment.getAuthorId()))
                        .withReplies(repliesByParent.getOrDefault(comment.getId(), List.of())))
                .toList();

        return PageResponse.of(content, topLevel.getNumber(), topLevel.getSize(),
                topLevel.getTotalElements());
    }

    @Override
    public void delete(String commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", commentId));

        AuthenticatedUser user = SecurityContextUtil.requireUser();
        boolean privileged = user.isStaff();
        if (!user.isOwner(comment.getAuthorId()) && !privileged) {
            throw new ForbiddenException(ErrorCode.NOT_RESOURCE_OWNER);
        }

        comment.setDeleted(true);
        commentRepository.save(comment);

        postRepository.findById(comment.getPostId()).ifPresent(post -> {
            post.setCommentCount((int) commentRepository.countByPostIdAndDeletedFalse(post.getId()));
            postRepository.save(post);
        });
    }
}
