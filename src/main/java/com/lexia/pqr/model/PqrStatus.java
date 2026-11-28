package com.lexia.pqr.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle of a PQR with its allowed transitions:
 * SUBMITTED -> UNDER_REVIEW -> IN_PROGRESS -> RESOLVED -> CLOSED.
 */
public enum PqrStatus {
    SUBMITTED,
    UNDER_REVIEW,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    public Set<PqrStatus> allowedTransitions() {
        return switch (this) {
            case SUBMITTED -> EnumSet.of(UNDER_REVIEW, CLOSED);
            case UNDER_REVIEW -> EnumSet.of(IN_PROGRESS, CLOSED);
            case IN_PROGRESS -> EnumSet.of(RESOLVED, CLOSED);
            case RESOLVED -> EnumSet.of(CLOSED, IN_PROGRESS);
            case CLOSED -> EnumSet.noneOf(PqrStatus.class);
        };
    }

    public boolean canTransitionTo(PqrStatus target) {
        return allowedTransitions().contains(target);
    }
}
