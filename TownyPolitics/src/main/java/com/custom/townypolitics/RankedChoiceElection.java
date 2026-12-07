package com.custom.townypolitics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RankedChoiceElection {

    public record Round(Map<UUID, Integer> counts, UUID eliminated) {}
    public record Result(UUID winner, boolean tied, List<Round> rounds) {}

    private RankedChoiceElection() {}

    public static Result count(List<UUID> candidates, List<List<UUID>> ballots) {
        LinkedHashSet<UUID> continuing = new LinkedHashSet<>(candidates);
        List<Round> rounds = new ArrayList<>();

        while (!continuing.isEmpty()) {
            Map<UUID, Integer> counts = new LinkedHashMap<>();
            continuing.forEach(candidate -> counts.put(candidate, 0));
            for (List<UUID> ballot : ballots) {
                for (UUID preference : ballot) {
                    if (continuing.contains(preference)) {
                        counts.merge(preference, 1, Integer::sum);
                        break;
                    }
                }
            }

            int activeVotes = counts.values().stream().mapToInt(Integer::intValue).sum();
            if (continuing.size() == 1) {
                UUID winner = continuing.iterator().next();
                rounds.add(new Round(Map.copyOf(counts), null));
                return new Result(activeVotes > 0 ? winner : null, activeVotes == 0, List.copyOf(rounds));
            }
            if (activeVotes == 0) {
                rounds.add(new Round(Map.copyOf(counts), null));
                return new Result(null, true, List.copyOf(rounds));
            }

            for (Map.Entry<UUID, Integer> entry : counts.entrySet()) {
                if (entry.getValue() * 2 > activeVotes) {
                    rounds.add(new Round(Map.copyOf(counts), null));
                    return new Result(entry.getKey(), false, List.copyOf(rounds));
                }
            }

            int lowest = counts.values().stream().min(Comparator.naturalOrder()).orElse(0);
            List<UUID> lowestCandidates = continuing.stream()
                    .filter(candidate -> counts.get(candidate) == lowest)
                    .sorted()
                    .toList();
            if (continuing.size() == 2 && counts.values().stream().distinct().count() == 1) {
                rounds.add(new Round(Map.copyOf(counts), null));
                return new Result(null, true, List.copyOf(rounds));
            }

            UUID eliminated = lowestCandidates.get(lowestCandidates.size() - 1);
            rounds.add(new Round(Map.copyOf(counts), eliminated));
            continuing.remove(eliminated);
        }

        return new Result(null, true, List.copyOf(rounds));
    }
}
