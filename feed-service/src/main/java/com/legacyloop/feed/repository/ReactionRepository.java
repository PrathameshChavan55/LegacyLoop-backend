package com.legacyloop.feed.repository;

import com.legacyloop.feed.document.Reaction;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReactionRepository extends MongoRepository<Reaction, String> {

    Optional<Reaction> findByPostIdAndUserId(String postId, Long userId);

    /** One query to mark "liked by me" across a whole feed page. */
    List<Reaction> findByPostIdInAndUserId(Collection<String> postIds, Long userId);

    long countByPostId(String postId);

    void deleteByPostIdAndUserId(String postId, Long userId);
}
