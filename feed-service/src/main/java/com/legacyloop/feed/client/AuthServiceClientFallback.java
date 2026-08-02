package com.legacyloop.feed.client;

import com.legacyloop.common.dto.ApiResponse;
import com.legacyloop.common.dto.UserSummaryDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class AuthServiceClientFallback implements FallbackFactory<AuthServiceClient> {

    @Override
    public AuthServiceClient create(Throwable cause) {
        log.error("auth-service unavailable - feed will render with placeholder authors", cause);
        return new AuthServiceClient() {
            @Override
            public ApiResponse<UserSummaryDto> getUser(Long userId) {
                return ApiResponse.success(UserSummaryDto.unknown(userId));
            }

            @Override
            public ApiResponse<List<UserSummaryDto>> getUsers(Map<String, List<Long>> body) {
                return ApiResponse.success(body.getOrDefault("userIds", List.of()).stream()
                        .map(UserSummaryDto::unknown).toList());
            }
        };
    }
}
