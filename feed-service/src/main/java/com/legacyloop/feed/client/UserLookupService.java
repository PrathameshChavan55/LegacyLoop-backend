package com.legacyloop.feed.client;

import com.legacyloop.common.constant.CacheConstants;
import com.legacyloop.common.dto.UserSummaryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserLookupService {

    private final AuthServiceClient authServiceClient;

    @Cacheable(value = CacheConstants.USER_SUMMARY, key = "#userId", unless = "#result == null")
    public UserSummaryDto getUser(Long userId) {
        return userId == null ? null : authServiceClient.getUser(userId).data();
    }

    /** One call per feed page, not one per post. */
    public Map<Long, UserSummaryDto> getUsers(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        List<Long> distinct = userIds.stream().filter(Objects::nonNull).distinct().toList();
        List<UserSummaryDto> summaries = authServiceClient.getUsers(Map.of("userIds", distinct)).data();
        if (summaries == null) {
            return Map.of();
        }
        return summaries.stream()
                .collect(Collectors.toMap(UserSummaryDto::userId, Function.identity(), (a, b) -> a));
    }
}
