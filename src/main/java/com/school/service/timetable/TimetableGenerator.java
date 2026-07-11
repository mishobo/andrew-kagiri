package com.school.service.timetable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Places lesson-card occurrences into day/period slots.
 *
 * Hard constraints: a teacher teaches one group at a time; a class group has
 * one lesson at a time; teacher unavailability is respected; pinned placements
 * are never moved.
 *
 * Soft constraints (penalties): more than one lesson of the same subject per
 * day for a group (unless doubles are allowed), uneven day spread, MUST_NOT
 * subject pairs running simultaneously, long teacher runs.
 *
 * Strategy: greedy min-cost placement in constrainedness order, then a
 * hill-climbing improvement pass with random restarts of individual
 * occurrences (simulated-annealing lite). Deterministic for a given seed.
 */
public class TimetableGenerator {

    public record CardSpec(long cardId, long teacherId, String groupKey, long subjectId,
                           int periodsPerWeek, boolean allowDouble, boolean highPriority) {}

    /** A concrete timetable slot: a day plus a lesson period. */
    public record SlotKey(String day, long periodId) {}

    public record Placement(long cardId, String day, long periodId, boolean pinned) {}

    public record Unavailable(long teacherId, String day, long periodId) {}

    public record MustNotPair(long subjectA, long subjectB) {}

    public record Request(List<CardSpec> cards, List<SlotKey> slots,
                          List<Unavailable> unavailability, List<MustNotPair> mustNotPairs,
                          List<Placement> pinned, long seed) {}

    public record Result(List<Placement> placements, double score, int required, int placed,
                         List<String> issues) {}

    private static final int IMPROVEMENT_ITERATIONS = 3000;

    public Result generate(Request request) {
        List<SlotKey> slots = request.slots();
        Map<SlotKey, Integer> slotIndex = new HashMap<>();
        for (int i = 0; i < slots.size(); i++) {
            slotIndex.put(slots.get(i), i);
        }
        Map<Long, CardSpec> cardsById = new HashMap<>();
        request.cards().forEach(c -> cardsById.put(c.cardId(), c));

        State state = new State(slots, request, cardsById);
        List<String> issues = new ArrayList<>();

        // Fix pinned placements first
        List<Placement> fixed = new ArrayList<>();
        for (Placement pin : request.pinned()) {
            CardSpec card = cardsById.get(pin.cardId());
            Integer index = slotIndex.get(new SlotKey(pin.day(), pin.periodId()));
            if (card == null || index == null) {
                continue;
            }
            state.occupy(card, index);
            fixed.add(new Placement(pin.cardId(), pin.day(), pin.periodId(), true));
        }

        // Occurrences still to place, most-constrained first
        Map<Long, Integer> teacherLoad = new HashMap<>();
        request.cards().forEach(c ->
                teacherLoad.merge(c.teacherId(), c.periodsPerWeek(), Integer::sum));
        Map<Long, Long> pinnedCount = new HashMap<>();
        fixed.forEach(p -> pinnedCount.merge(p.cardId(), 1L, Long::sum));

        List<CardSpec> order = new ArrayList<>(request.cards());
        order.sort((a, b) -> {
            if (a.highPriority() != b.highPriority()) {
                return a.highPriority() ? -1 : 1;
            }
            int loadCompare = Integer.compare(teacherLoad.get(b.teacherId()), teacherLoad.get(a.teacherId()));
            if (loadCompare != 0) {
                return loadCompare;
            }
            return Long.compare(a.cardId(), b.cardId());
        });

        Random random = new Random(request.seed());
        List<CardSpec> placedCards = new ArrayList<>();
        List<Integer> placedSlots = new ArrayList<>();

        int required = 0;
        for (CardSpec card : order) {
            int remaining = card.periodsPerWeek() - pinnedCount.getOrDefault(card.cardId(), 0L).intValue();
            required += card.periodsPerWeek();
            for (int i = 0; i < remaining; i++) {
                int best = -1;
                double bestCost = Double.MAX_VALUE;
                for (int s = 0; s < slots.size(); s++) {
                    if (!state.canPlace(card, s)) {
                        continue;
                    }
                    double cost = state.cost(card, s) + random.nextDouble() * 0.01;
                    if (cost < bestCost) {
                        bestCost = cost;
                        best = s;
                    }
                }
                if (best < 0) {
                    issues.add("Could not place all lessons for card " + card.cardId()
                            + " (" + card.groupKey() + "): no free compatible slot");
                    continue;
                }
                state.occupy(card, best);
                placedCards.add(card);
                placedSlots.add(best);
            }
        }

        // Improvement pass: try relocating random occurrences to cheaper slots
        for (int iteration = 0; iteration < IMPROVEMENT_ITERATIONS && !placedCards.isEmpty(); iteration++) {
            int pick = random.nextInt(placedCards.size());
            CardSpec card = placedCards.get(pick);
            int currentSlot = placedSlots.get(pick);
            state.release(card, currentSlot);
            double currentCost = state.cost(card, currentSlot);
            int candidate = random.nextInt(slots.size());
            if (state.canPlace(card, candidate) && state.cost(card, candidate) < currentCost) {
                state.occupy(card, candidate);
                placedSlots.set(pick, candidate);
            } else {
                state.occupy(card, currentSlot);
            }
        }

        List<Placement> result = new ArrayList<>(fixed);
        double totalPenalty = 0;
        for (int i = 0; i < placedCards.size(); i++) {
            CardSpec card = placedCards.get(i);
            int slot = placedSlots.get(i);
            state.release(card, slot);
            totalPenalty += state.cost(card, slot);
            state.occupy(card, slot);
            SlotKey key = slots.get(slot);
            result.add(new Placement(card.cardId(), key.day(), key.periodId(), false));
        }

        int placed = result.size();
        double placedRatio = required == 0 ? 1.0 : (double) placed / required;
        double quality = placed == 0 ? 1.0 : Math.max(0, 1.0 - totalPenalty / (placed * 4.0));
        double score = Math.round((placedRatio * 0.7 + quality * 0.3) * 10000) / 100.0;
        return new Result(result, score, required, placed, issues);
    }

    /** Occupancy tracking plus soft-cost evaluation. */
    private static class State {

        private final List<SlotKey> slots;
        private final Set<Long> teacherBusy = new HashSet<>();           // teacherId * nSlots + slot
        private final Map<String, boolean[]> groupBusy = new HashMap<>();
        private final Set<Long> teacherUnavailable = new HashSet<>();
        private final Map<String, Integer> groupSubjectDayCount = new HashMap<>(); // group:subject:day
        private final Map<Long, Integer> teacherDayCount = new HashMap<>();        // teacher * 8 + dayIdx
        private final Map<String, Integer> subjectSlotCount = new HashMap<>();     // subject:slotIdx (for MUST_NOT)
        private final Map<Long, Set<Long>> mustNot = new HashMap<>();
        private final Map<String, List<Integer>> dayIndexes = new HashMap<>();
        private final List<String> dayOf;
        private final List<Integer> dayIdxOf;
        private final int slotCount;

        State(List<SlotKey> slots, Request request, Map<Long, CardSpec> cards) {
            this.slots = slots;
            this.slotCount = slots.size();
            this.dayOf = new ArrayList<>(slotCount);
            this.dayIdxOf = new ArrayList<>(slotCount);
            List<String> distinctDays = slots.stream().map(SlotKey::day).distinct().toList();
            for (int i = 0; i < slotCount; i++) {
                String day = slots.get(i).day();
                dayOf.add(day);
                dayIdxOf.add(distinctDays.indexOf(day));
                dayIndexes.computeIfAbsent(day, k -> new ArrayList<>()).add(i);
            }
            for (Unavailable u : request.unavailability()) {
                int index = indexOf(u.day(), u.periodId());
                if (index >= 0) {
                    teacherUnavailable.add(u.teacherId() * (long) slotCount + index);
                }
            }
            for (MustNotPair pair : request.mustNotPairs()) {
                mustNot.computeIfAbsent(pair.subjectA(), k -> new HashSet<>()).add(pair.subjectB());
                mustNot.computeIfAbsent(pair.subjectB(), k -> new HashSet<>()).add(pair.subjectA());
            }
        }

        private int indexOf(String day, long periodId) {
            for (int i = 0; i < slotCount; i++) {
                SlotKey key = slots.get(i);
                if (key.day().equals(day) && key.periodId() == periodId) {
                    return i;
                }
            }
            return -1;
        }

        boolean canPlace(CardSpec card, int slot) {
            if (teacherBusy.contains(card.teacherId() * (long) slotCount + slot)) {
                return false;
            }
            if (teacherUnavailable.contains(card.teacherId() * (long) slotCount + slot)) {
                return false;
            }
            boolean[] group = groupBusy.get(card.groupKey());
            return group == null || !group[slot];
        }

        double cost(CardSpec card, int slot) {
            double cost = 0;
            String day = dayOf.get(slot);
            int sameSubjectToday = groupSubjectDayCount.getOrDefault(
                    card.groupKey() + ":" + card.subjectId() + ":" + day, 0);
            if (sameSubjectToday >= 1) {
                cost += card.allowDouble() && sameSubjectToday == 1 ? 0.5 : 3.0;
            }
            int teacherToday = teacherDayCount.getOrDefault(
                    card.teacherId() * 8L + dayIdxOf.get(slot), 0);
            if (teacherToday >= 6) {
                cost += 1.5;
            } else if (teacherToday >= 5) {
                cost += 0.5;
            }
            Set<Long> conflicts = mustNot.get(card.subjectId());
            if (conflicts != null) {
                for (Long other : conflicts) {
                    if (subjectSlotCount.getOrDefault(other + ":" + slot, 0) > 0) {
                        cost += 2.0;
                        break;
                    }
                }
            }
            return cost;
        }

        void occupy(CardSpec card, int slot) {
            teacherBusy.add(card.teacherId() * (long) slotCount + slot);
            groupBusy.computeIfAbsent(card.groupKey(), k -> new boolean[slotCount])[slot] = true;
            groupSubjectDayCount.merge(
                    card.groupKey() + ":" + card.subjectId() + ":" + dayOf.get(slot), 1, Integer::sum);
            teacherDayCount.merge(card.teacherId() * 8L + dayIdxOf.get(slot), 1, Integer::sum);
            subjectSlotCount.merge(card.subjectId() + ":" + slot, 1, Integer::sum);
        }

        void release(CardSpec card, int slot) {
            teacherBusy.remove(card.teacherId() * (long) slotCount + slot);
            boolean[] group = groupBusy.get(card.groupKey());
            if (group != null) {
                group[slot] = false;
            }
            groupSubjectDayCount.merge(
                    card.groupKey() + ":" + card.subjectId() + ":" + dayOf.get(slot), -1, Integer::sum);
            teacherDayCount.merge(card.teacherId() * 8L + dayIdxOf.get(slot), -1, Integer::sum);
            subjectSlotCount.merge(card.subjectId() + ":" + slot, -1, Integer::sum);
        }
    }
}
