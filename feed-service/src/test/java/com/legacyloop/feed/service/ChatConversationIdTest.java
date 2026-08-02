package com.legacyloop.feed.service;

import com.legacyloop.feed.service.impl.ChatServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChatConversationIdTest {

    @Test
    @DisplayName("both participants derive the same conversation key")
    void isSymmetric() {
        assertThat(ChatServiceImpl.conversationId(7L, 19L))
                .isEqualTo(ChatServiceImpl.conversationId(19L, 7L))
                .isEqualTo("7:19");
    }

    @Test
    @DisplayName("different pairs never collide")
    void distinctPairsDiffer() {
        assertThat(ChatServiceImpl.conversationId(1L, 12L))
                .isNotEqualTo(ChatServiceImpl.conversationId(11L, 2L));
    }
}
