package com.legacyloop.payment.repository;

import com.legacyloop.payment.entity.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

    boolean existsByGatewayEventId(String gatewayEventId);

    List<WebhookEvent> findByProcessedFalse();
}
