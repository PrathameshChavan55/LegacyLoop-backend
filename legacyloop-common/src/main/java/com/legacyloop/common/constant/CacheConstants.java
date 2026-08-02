package com.legacyloop.common.constant;

import java.time.Duration;

public final class CacheConstants {

    private CacheConstants() {
    }

    public static final String USER_SUMMARY = "userSummary";
    public static final String JOB_DETAIL = "jobDetail";
    public static final String TRENDING_POSTS = "trendingPosts";
    public static final String PLACEMENT_STATS = "placementStats";
    public static final String PREMIUM_PLANS = "premiumPlans";

    public static final Duration USER_SUMMARY_TTL = Duration.ofMinutes(10);
    public static final Duration JOB_DETAIL_TTL = Duration.ofMinutes(5);
    public static final Duration TRENDING_POSTS_TTL = Duration.ofMinutes(15);
    public static final Duration PLACEMENT_STATS_TTL = Duration.ofMinutes(30);
    public static final Duration PREMIUM_PLANS_TTL = Duration.ofHours(6);
}
