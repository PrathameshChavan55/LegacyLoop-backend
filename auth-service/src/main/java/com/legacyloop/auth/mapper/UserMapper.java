package com.legacyloop.auth.mapper;

import com.legacyloop.auth.entity.AuditLog;
import com.legacyloop.auth.entity.LoginHistory;
import com.legacyloop.auth.entity.RoleEntity;
import com.legacyloop.auth.entity.User;
import com.legacyloop.auth.dto.response.AuditLogResponse;
import com.legacyloop.auth.dto.response.LoginHistoryResponse;
import com.legacyloop.auth.dto.response.UserResponse;
import com.legacyloop.common.dto.UserSummaryDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {

    @Mapping(target = "roles", source = "roles")
    UserResponse toResponse(User user);

    List<UserResponse> toResponseList(List<User> users);

    LoginHistoryResponse toResponse(LoginHistory history);

    AuditLogResponse toResponse(AuditLog auditLog);

    /**
     * The cross-service view. Deliberately narrow: core/feed/payment get a name, an avatar
     * and a premium flag - never a password hash, a PRN or a contact number.
     */
    default UserSummaryDto toSummary(User user) {
        if (user == null) {
            return null;
        }
        String role = user.getRoles().stream()
                .findFirst()
                .map(r -> r.getName().name())
                .orElse(null);
        return new UserSummaryDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                role,
                user.getAvatarUrl(),
                user.getHeadline(),
                user.isPremiumActive(),
                user.getStatus() == com.legacyloop.common.enums.UserStatus.ACTIVE);
    }

    default String roleToString(RoleEntity role) {
        return role == null || role.getName() == null ? null : role.getName().name();
    }
}
