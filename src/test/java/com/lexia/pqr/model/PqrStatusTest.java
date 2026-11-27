package com.lexia.pqr.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PqrStatusTest {

    @Test
    @DisplayName("Happy path SUBMITTED -> UNDER_REVIEW -> IN_PROGRESS -> RESOLVED -> CLOSED is allowed")
    void happyPath() {
        assertThat(PqrStatus.SUBMITTED.canTransitionTo(PqrStatus.UNDER_REVIEW)).isTrue();
        assertThat(PqrStatus.UNDER_REVIEW.canTransitionTo(PqrStatus.IN_PROGRESS)).isTrue();
        assertThat(PqrStatus.IN_PROGRESS.canTransitionTo(PqrStatus.RESOLVED)).isTrue();
        assertThat(PqrStatus.RESOLVED.canTransitionTo(PqrStatus.CLOSED)).isTrue();
    }

    @Test
    @DisplayName("Steps cannot be skipped or repeated")
    void invalidTransitions() {
        assertThat(PqrStatus.SUBMITTED.canTransitionTo(PqrStatus.RESOLVED)).isFalse();
        assertThat(PqrStatus.SUBMITTED.canTransitionTo(PqrStatus.SUBMITTED)).isFalse();
        assertThat(PqrStatus.UNDER_REVIEW.canTransitionTo(PqrStatus.SUBMITTED)).isFalse();
    }

    @Test
    @DisplayName("CLOSED is a terminal state")
    void closedIsTerminal() {
        for (PqrStatus target : PqrStatus.values()) {
            assertThat(PqrStatus.CLOSED.canTransitionTo(target)).isFalse();
        }
    }
}
