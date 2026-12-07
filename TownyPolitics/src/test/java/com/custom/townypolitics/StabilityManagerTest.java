package com.custom.townypolitics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StabilityManagerTest {

    @Test
    void calculatesAndClampsNationStability() {
        assertEquals(66.25, StabilityManager.calculateNationStability(75, 4, 2, 1, 0, 0, 0));
        assertEquals(100.0, StabilityManager.calculateNationStability(95, 1, 1, 0, 20, 0, 0));
        assertEquals(0.0, StabilityManager.calculateNationStability(10, 1, 0, 1, 0, 0, 0));
        assertEquals(100.0, StabilityManager.calculateNationStability(0, 0, 0, 0, 0, 0, 0));
    }

    @Test
    void civilWarThresholdIsStrictlyBelowConfiguredValue() {
        assertTrue(StabilityManager.isCivilWarTriggered(9.99, 10.0));
        assertFalse(StabilityManager.isCivilWarTriggered(10.0, 10.0));
        assertFalse(StabilityManager.isCivilWarTriggered(10.01, 10.0));
    }
}
