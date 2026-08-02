package com.legacyloop.common.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationStatusTest {

    @Test
    @DisplayName("a fresh application can move to review, shortlist, reject or withdraw")
    void appliedAllowsExpectedTransitions() {
        assertThat(ApplicationStatus.APPLIED.allowedNext())
                .containsExactlyInAnyOrder(ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SHORTLISTED,
                        ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN);
    }

    @Test
    @DisplayName("an application cannot jump straight from applied to selected")
    void appliedCannotJumpToSelected() {
        assertThat(ApplicationStatus.APPLIED.canTransitionTo(ApplicationStatus.SELECTED)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"SELECTED", "REJECTED", "WITHDRAWN"})
    @DisplayName("terminal states accept no further transition")
    void terminalStatesAreClosed(ApplicationStatus status) {
        assertThat(status.isTerminal()).isTrue();
        assertThat(status.canTransitionTo(ApplicationStatus.UNDER_REVIEW)).isFalse();
    }

    @Test
    void nullTargetIsNeverAllowed() {
        assertThat(ApplicationStatus.APPLIED.canTransitionTo(null)).isFalse();
    }
}
