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
import com.legacyloop.feed.constant.FeedConstants;
import com.legacyloop.feed.document.Post;
import com.legacyloop.feed.document.Reaction;
import com.legacyloop.feed.dto.request.CreatePostRequest;
import com.legacyloop.feed.dto.response.PostResponse;
import com.legacyloop.feed.mapper.FeedMapper;
import com.legacyloop.feed.repository.PostRepository;
import com.legacyloop.feed.repository.ReactionRepository;
import com.legacyloop.feed.service.PostService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostServiceImpl implements PostService {

    private static final Pattern HASHTAG = Pattern.compile("#(\\w{2,40})");

    private final PostRepository postRepository;
    private final ReactionRepository reactionRepository;
    private final UserLookupService userLookupService;
    private final SimpMessagingTemplate messagingTemplate;
    private final FeedMapper mapper;

    @Override
    public PostResponse create(CreatePostRequest request) {
        AuthenticatedUser user = SecurityContextUtil.requireUser();

        boolean announcement = Boolean.TRUE.equals(request.announcement());
        boolean pinned = Boolean.TRUE.equals(request.pinned());

        // SRS REQ-2.4: only a placement head pins drive announcements.
        if ((announcement || pinned) && !canAnnounce(user)) {
            throw new ForbiddenException(ErrorCode.PIN_NOT_PERMITTED);
        }

        Post post = Post.builder()
                .authorId(user.userId())
                .content(request.content().trim())
                .mediaUrls(request.mediaUrls() == null ? new ArrayList<>() : request.mediaUrls())
                .hashtags(extractHashtags(request.content()))
                .type(announcement ? FeedConstants.TYPE_ANNOUNCEMENT : FeedConstants.TYPE_POST)
                .pinned(pinned)
                .likeCount(0)
                .commentCount(0)
                .deleted(false)
                .build();

        Post saved = postRepository.save(post);
        PostResponse response = mapper.toResponse(saved)
                .withAuthor(userLookupService.getUser(user.userId()));

        // Live-prepend on every connected client's feed.
        messagingTemplate.convertAndSend(FeedConstants.TOPIC_FEED, response);
        log.info("User {} created {} {}", user.userId(), saved.getType(), saved.getId());
        return response;
    }

    private boolean canAnnounce(AuthenticatedUser user) {
        return user.isStaff();
    }

    /** "#Java is fun #springboot" -> [java, springboot] */
    private List<String> extractHashtags(String content) {
        Matcher matcher = HASHTAG.matcher(content);
        List<String> tags = new ArrayList<>();
        while (matcher.find() && tags.size() < 10) {
            String tag = matcher.group(1).toLowerCase();
            if (!tags.contains(tag)) {
                tags.add(tag);
            }
        }
        return tags;
    }

    @Override
    public PageResponse<PostResponse> feed(Pageable pageable) {
        return hydrate(postRepository.findFeed(pageable));
    }

    @Override
    public PageResponse<PostResponse> search(String query, Pageable pageable) {
        return hydrate(postRepository.search(query, pageable));
    }

    @Override
    public PageResponse<PostResponse> byHashtag(String hashtag, Pageable pageable) {
        String normalised = hashtag.startsWith("#") ? hashtag.substring(1) : hashtag;
        return hydrate(postRepository.findByHashtagsContainingAndDeletedFalseOrderByCreatedAtDesc(
                normalised.toLowerCase(), pageable));
    }

    @Override
    public List<PostResponse> trending() {
        List<Post> posts = postRepository.findTrendingSince(
                Instant.now().minus(FeedConstants.TRENDING_WINDOW),
                PageRequest.of(0, FeedConstants.TRENDING_LIMIT));
        return hydrateList(posts);
    }

    @Override
    public PostResponse getById(String postId) {
        Post post = load(postId);
        return hydrateList(List.of(post)).get(0);
    }

    @Override
    public void delete(String postId) {
        Post post = load(postId);
        AuthenticatedUser user = SecurityContextUtil.requireUser();
        if (!user.isOwner(post.getAuthorId()) && !canAnnounce(user)) {
            throw new ForbiddenException(ErrorCode.NOT_RESOURCE_OWNER);
        }
        // Soft delete: comment threads and notification links stay coherent.
        post.setDeleted(true);
        postRepository.save(post);
        log.info("Post {} deleted by user {}", postId, user.userId());
    }

    @Override
    public PostResponse setPinned(String postId, boolean pinned) {
        if (!canAnnounce(SecurityContextUtil.requireUser())) {
            throw new ForbiddenException(ErrorCode.PIN_NOT_PERMITTED);
        }
        Post post = load(postId);
        post.setPinned(pinned);
        return hydrateList(List.of(postRepository.save(post))).get(0);
    }

    @Override
    public PostResponse toggleLike(String postId) {
        Post post = load(postId);
        Long userId = SecurityContextUtil.requireUserId();

        boolean nowLiked;
        var existing = reactionRepository.findByPostIdAndUserId(postId, userId);
        if (existing.isPresent()) {
            reactionRepository.delete(existing.get());
            nowLiked = false;
        } else {
            try {
                reactionRepository.save(Reaction.builder()
                        .postId(postId).userId(userId).type("LIKE").build());
                nowLiked = true;
            } catch (DuplicateKeyException ex) {
                // Two taps racing each other; the unique index already settled it.
                nowLiked = true;
            }
        }

        // Recount rather than increment: the count can never drift out of sync.
        post.setLikeCount((int) reactionRepository.countByPostId(postId));
        Post saved = postRepository.save(post);

        return mapper.toResponse(saved)
                .withAuthor(userLookupService.getUser(saved.getAuthorId()))
                .withLiked(nowLiked);
    }

    private Post load(String postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post", "id", postId));
        if (post.isDeleted()) {
            throw new ResourceNotFoundException("Post", "id", postId);
        }
        return post;
    }

    // ---------- hydration: two queries per page, regardless of page size ----------

    private PageResponse<PostResponse> hydrate(Page<Post> page) {
        List<PostResponse> hydrated = hydrateList(page.getContent());
        return PageResponse.of(hydrated, page.getNumber(), page.getSize(), page.getTotalElements());
    }

    private List<PostResponse> hydrateList(List<Post> posts) {
        if (posts.isEmpty()) {
            return List.of();
        }
        Map<Long, UserSummaryDto> authors = userLookupService.getUsers(
                posts.stream().map(Post::getAuthorId).toList());

        Long currentUserId = SecurityContextUtil.currentUser()
                .map(AuthenticatedUser::userId).orElse(null);

        Set<String> likedPostIds = currentUserId == null ? Set.of()
                : reactionRepository
                .findByPostIdInAndUserId(posts.stream().map(Post::getId).toList(), currentUserId)
                .stream().map(Reaction::getPostId).collect(Collectors.toSet());

        return posts.stream()
                .map(post -> mapper.toResponse(post)
                        .withAuthor(authors.get(post.getAuthorId()))
                        .withLiked(likedPostIds.contains(post.getId())))
                .toList();
    }
}
