package com.legacyloop.feed.service;

import com.legacyloop.feed.dto.response.ConnectionResponse;

import java.util.List;
import java.util.Set;

/**
 * Connection requests between people on the platform: send, accept, reject, withdraw.
 *
 * <p>Ported from the ASP.NET build's ConnectionService. Two behaviours are deliberately
 * different, and both were bugs there rather than decisions:</p>
 * <ul>
 *   <li>The old code returned <em>null</em> for "you cannot connect to yourself", "you are
 *       already connected" and "that request already exists" alike, which the controller
 *       turned into one 400 with a message covering all three. Each now throws with its own
 *       message, because the three need different things from the person reading them.</li>
 *   <li>A rejected request was terminal - the row stayed REJECTED forever and neither side
 *       could try again. Sending to someone who previously rejected you now reopens the same
 *       row as PENDING.</li>
 * </ul>
 */
public interface ConnectionService {

    /** Everything involving you, any status, newest first. */
    List<ConnectionResponse> myConnections();

    /** Requests waiting on YOUR decision - the ones with Accept and Ignore buttons. */
    List<ConnectionResponse> pendingForMe();

    /** Badge count for the Network tab. */
    long pendingCount();

    ConnectionResponse sendRequest(Long recipientId);

    ConnectionResponse accept(String connectionId);

    ConnectionResponse reject(String connectionId);

    /** Take back a request you sent that has not been answered yet. */
    void withdraw(String connectionId);

    /** Remove someone you are connected to. */
    void remove(String connectionId);

    /**
     * Which of these people you are already connected to. Used to badge a directory listing
     * without one round trip per row.
     */
    Set<Long> acceptedPeerIds();

    boolean isConnectedTo(Long otherUserId);
}
