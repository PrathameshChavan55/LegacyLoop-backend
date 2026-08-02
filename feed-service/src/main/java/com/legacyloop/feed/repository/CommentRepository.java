package com.legacyloop.feed.repository;

import com.legacyloop.feed.document.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends MongoRepository<Comment, String> {

    Page<Comment> findByPostIdAndParentCommentIdIsNullAndDeletedFalseOrderByCreatedAtAsc(
            String postId, Pageable pageable);

    List<Comment> findByParentCommentIdInAndDeletedFalseOrderByCreatedAtAsc(List<String> parentIds);

    long countByPostIdAndDeletedFalse(String postId);
}
