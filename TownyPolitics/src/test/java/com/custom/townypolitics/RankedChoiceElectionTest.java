package com.custom.townypolitics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankedChoiceElectionTest {

    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID C = UUID.fromString("00000000-0000-0000-0000-000000000003");

    @Test
    void transfersEliminatedCandidatePreferences() {
        RankedChoiceElection.Result result = RankedChoiceElection.count(
                List.of(A, B, C),
                List.of(List.of(A, B, C), List.of(A, C, B), List.of(A, B),
                        List.of(B, A), List.of(B, C), List.of(C, B), List.of(C, B)));

        assertEquals(B, result.winner());
        assertEquals(2, result.rounds().size());
        assertEquals(4, result.rounds().get(1).counts().get(B));
    }

    @Test
    void reportsTieWhenFinalCandidatesHaveEqualVotes() {
        RankedChoiceElection.Result result = RankedChoiceElection.count(
                List.of(A, B), List.of(List.of(A), List.of(B)));

        assertNull(result.winner());
        assertTrue(result.tied());
    }

    @Test
    void electsCandidateWithMajorityOfActiveBallots() {
        RankedChoiceElection.Result result = RankedChoiceElection.count(
                List.of(A, B), List.of(List.of(A), List.of(A), List.of(A), List.of(B)));

        assertEquals(A, result.winner());
        assertEquals(1, result.rounds().size());
    }
}
