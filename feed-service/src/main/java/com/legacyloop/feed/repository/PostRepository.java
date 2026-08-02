package com.legacyloop.feed.repository;

import com.legacyloop.feed.document.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostRepository extends MongoRepository<Post, String> {

    /** The main feed: pinned announcements first, then newest (SRS REQ-2.2 / REQ-2.4). */
    @Query(value = "{ 'deleted': false }", sort = "{ 'pinned': -1, 'createdAt': -1 }")
    Page<Post> findFeed(Pageable pageable);

    Page<Post> findByAuthorIdAndDeletedFalseOrderByCreatedAtDesc(Long authorId, Pageable pageable);

    Page<Post> findByHashtagsContainingAndDeletedFalseOrderByCreatedAtDesc(String hashtag, Pageable pageable);

    @Query("{ 'deleted': false, '$text': { '$search': ?0 } }")
    Page<Post> search(String text, Pageable pageable);

    List<Post> findByPinnedTrueAndDeletedFalseOrderByCreatedAtDesc();

    /** Trending = most engagement in the recent window; computed by the service, cached in Redis. */
    @Query(value = "{ 'deleted': false, 'createdAt': { '$gte': ?0 } }",
            sort = "{ 'likeCount': -1, 'commentCount': -1 }")
    List<Post> findTrendingSince(java.time.Instant since, Pageable pageable);
}
