package com.legacyloop.feed.repository;

import com.legacyloop.feed.document.Connection;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConnectionRepository extends MongoRepository<Connection, String> {

    /** Either direction, one lookup - the pair key is direction-independent. */
    Optional<Connection> findByPairKey(String pairKey);

    /** Everything involving this person, any status. Drives the Network screen. */
    @Query("{ $or: [ { 'requesterId': ?0 }, { 'recipientId': ?0 } ] }")
    List<Connection> findAllInvolving(Long userId);

    @Query("{ $or: [ { 'requesterId': ?0 }, { 'recipientId': ?0 } ], 'status': 'ACCEPTED' }")
    List<Connection> findAcceptedFor(Long userId);

    long countByRecipientIdAndStatus(Long recipientId, String status);

    List<Connection> findByPairKeyIn(List<String> pairKeys);
}
