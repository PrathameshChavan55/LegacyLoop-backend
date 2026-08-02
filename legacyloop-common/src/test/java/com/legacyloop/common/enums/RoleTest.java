package com.legacyloop.common.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class RoleTest {

    @ParameterizedTest
    @ValueSource(strings = {"student", "STUDENT", "role_student", "ROLE_STUDENT", " Student "})
    void parsesRoleRegardlessOfCaseOrPrefix(String input) {
        assertThat(Role.from(input)).isEqualTo(Role.ROLE_STUDENT);
    }

    @ParameterizedTest
    @CsvSource({
            "ROLE_PLACEMENT_HEAD, ROLE_INSTITUTION_STAFF",
            "PLACEMENT_HEAD,      ROLE_INSTITUTION_STAFF",
            "ROLE_ADMIN,          ROLE_PLATFORM_ADMIN",
            "ADMIN,               ROLE_PLATFORM_ADMIN",
    })
    @DisplayName("tokens issued before the rename still resolve")
    void legacyRoleNamesStillResolve(String legacy, Role expected) {
        assertThat(Role.from(legacy)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ROLE_FACULTY", "faculty", "recruiter", ""})
    void rejectsRolesThatDoNotExist(String input) {
        assertThat(Role.from(input)).isNull();
    }

    @Test
    @DisplayName("only students and alumni can self-register")
    void selfRegistrationIsLimited() {
        assertThat(Role.ROLE_STUDENT.isSelfRegisterable()).isTrue();
        assertThat(Role.ROLE_ALUMNI.isSelfRegisterable()).isTrue();
        assertThat(Role.ROLE_INSTITUTION_STAFF.isSelfRegisterable()).isFalse();
        assertThat(Role.ROLE_PLATFORM_ADMIN.isSelfRegisterable()).isFalse();
    }

    @Test
    void privilegedRolesAreStaffAndPlatformAdmin() {
        assertThat(Role.ROLE_INSTITUTION_STAFF.isPrivileged()).isTrue();
        assertThat(Role.ROLE_PLATFORM_ADMIN.isPrivileged()).isTrue();
        assertThat(Role.ROLE_STUDENT.isPrivileged()).isFalse();
    }

    @Test
    @DisplayName("display names are defaults an institution may override, not authorities")
    void displayNameIsSeparateFromAuthority() {
        assertThat(Role.ROLE_INSTITUTION_STAFF.getDefaultDisplayName()).isEqualTo("Institution Staff");
        assertThat(Role.ROLE_INSTITUTION_STAFF.shortName()).isEqualTo("INSTITUTION_STAFF");
    }
}
