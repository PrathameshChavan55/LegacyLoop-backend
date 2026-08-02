// Runs once, automatically, on first MongoDB container start.
// Creates the app user, the collections feed-service uses, and the indexes that keep the
// feed queries off a collection scan.

const dbName = process.env.MONGO_INITDB_DATABASE || 'legacyloop_feed';
const appUser = process.env.MONGO_APP_USER || 'legacyloop';
const appPassword = process.env.MONGO_APP_PASSWORD || 'legacyloop';

const feed = db.getSiblingDB(dbName);

feed.createUser({
    user: appUser,
    pwd: appPassword,
    roles: [{ role: 'readWrite', db: dbName }]
});

['posts', 'comments', 'reactions', 'announcements', 'activity_logs', 'chat_messages',
 'notifications', 'processed_events'].forEach(name => {
    if (!feed.getCollectionNames().includes(name)) {
        feed.createCollection(name);
    }
});

// ---- posts: pinned announcements first, then newest (SRS REQ-2.2 / REQ-2.4) ----
feed.posts.createIndex({ pinned: -1, createdAt: -1 });
feed.posts.createIndex({ authorId: 1, createdAt: -1 });
feed.posts.createIndex({ hashtags: 1, createdAt: -1 });
feed.posts.createIndex({ content: 'text' }, { name: 'post_text_search' });

// ---- comments: threaded reads by post ----
feed.comments.createIndex({ postId: 1, createdAt: 1 });
feed.comments.createIndex({ parentCommentId: 1, createdAt: 1 });

// ---- reactions: one reaction per user per post ----
feed.reactions.createIndex({ postId: 1, userId: 1 }, { unique: true });

// ---- chat: history retrieval per conversation (SRS REQ-8.2) ----
feed.chat_messages.createIndex({ conversationId: 1, sentAt: -1 });
feed.chat_messages.createIndex({ recipientId: 1, read: 1 });

// ---- notifications: unread badge query ----
feed.notifications.createIndex({ recipientUserId: 1, read: 1, createdAt: -1 });
// auto-purge notifications after 60 days
feed.notifications.createIndex({ createdAt: 1 }, { expireAfterSeconds: 60 * 60 * 24 * 60 });

// ---- idempotency: a redelivered RabbitMQ message must be a no-op ----
feed.processed_events.createIndex({ eventId: 1 }, { unique: true });
feed.processed_events.createIndex({ processedAt: 1 }, { expireAfterSeconds: 60 * 60 * 24 * 7 });

// ---- activity log ----
feed.activity_logs.createIndex({ userId: 1, createdAt: -1 });

print('legacyloop_feed initialised: collections + indexes ready');
