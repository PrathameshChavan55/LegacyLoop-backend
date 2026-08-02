package com.legacyloop.feed.websocket;

import java.security.Principal;

/** The principal Spring uses to route /user/queue/** to the right session. */
public record StompPrincipal(String name, Long userId) implements Principal {

    @Override
    public String getName() {
        return name;
    }
}
