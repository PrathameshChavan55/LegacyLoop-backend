package com.legacyloop.common.enums;

import java.util.EnumSet;
import java.util.Set;

public enum ApplicationStatus {

    APPLIED,
    UNDER_REVIEW,
    SHORTLISTED,
    REFERRED,
    INTERVIEW_SCHEDULED,
    SELECTED,
    REJECTED,
    WITHDRAWN;

    /** Legal forward transitions - checked in the service layer, not the controller. */
    public Set<ApplicationStatus> allowedNext() {
        return switch (this) {
            case APPLIED -> EnumSet.of(UNDER_REVIEW, SHORTLISTED, REJECTED, WITHDRAWN);
            case UNDER_REVIEW -> EnumSet.of(SHORTLISTED, REJECTED, WITHDRAWN);
            case SHORTLISTED -> EnumSet.of(REFERRED, INTERVIEW_SCHEDULED, REJECTED, WITHDRAWN);
            case REFERRED -> EnumSet.of(INTERVIEW_SCHEDULED, REJECTED, WITHDRAWN);
            case INTERVIEW_SCHEDULED -> EnumSet.of(SELECTED, REJECTED, WITHDRAWN);
            case SELECTED, REJECTED, WITHDRAWN -> EnumSet.noneOf(ApplicationStatus.class);
        };
    }

    public boolean canTransitionTo(ApplicationStatus target) {
        return target != null && allowedNext().contains(target);
    }

    public boolean isTerminal() {
        return allowedNext().isEmpty();
    }
}
