package com.school.service.timetable;

import com.school.service.timetable.TimetableGenerator.CardSpec;
import com.school.service.timetable.TimetableGenerator.MustNotPair;
import com.school.service.timetable.TimetableGenerator.Placement;
import com.school.service.timetable.TimetableGenerator.Request;
import com.school.service.timetable.TimetableGenerator.Result;
import com.school.service.timetable.TimetableGenerator.SlotKey;
import com.school.service.timetable.TimetableGenerator.Unavailable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TimetableGeneratorTest {

    private static final List<String> DAYS = List.of("MON", "TUE", "WED", "THU", "FRI");

    private final TimetableGenerator generator = new TimetableGenerator();

    private List<SlotKey> slots(int periodsPerDay) {
        List<SlotKey> slots = new ArrayList<>();
        for (String day : DAYS) {
            for (long p = 1; p <= periodsPerDay; p++) {
                slots.add(new SlotKey(day, p));
            }
        }
        return slots;
    }

    @Test
    void placesAllLessonsWhenCapacityAllows() {
        List<CardSpec> cards = List.of(
                new CardSpec(1, 100, "g1", 10, 5, false, false),
                new CardSpec(2, 100, "g2", 10, 5, false, false),
                new CardSpec(3, 101, "g1", 11, 4, false, false));
        Result result = generator.generate(new Request(cards, slots(8), List.of(), List.of(), List.of(), 42));

        assertThat(result.placed()).isEqualTo(14);
        assertThat(result.required()).isEqualTo(14);
        assertThat(result.issues()).isEmpty();
        assertThat(result.score()).isGreaterThan(90);
    }

    @Test
    void neverDoubleBooksTeacherOrGroup() {
        List<CardSpec> cards = new ArrayList<>();
        long cardId = 1;
        // 4 teachers × 4 groups, heavy load
        for (long teacher = 1; teacher <= 4; teacher++) {
            for (int group = 1; group <= 4; group++) {
                cards.add(new CardSpec(cardId++, teacher, "g" + group, teacher * 10, 5, false, false));
            }
        }
        Result result = generator.generate(new Request(cards, slots(8), List.of(), List.of(), List.of(), 7));

        Map<Long, CardSpec> byId = new HashMap<>();
        cards.forEach(c -> byId.put(c.cardId(), c));
        Set<String> teacherSlots = new HashSet<>();
        Set<String> groupSlots = new HashSet<>();
        for (Placement p : result.placements()) {
            CardSpec card = byId.get(p.cardId());
            assertThat(teacherSlots.add(card.teacherId() + ":" + p.day() + ":" + p.periodId()))
                    .as("teacher %s double-booked at %s p%s", card.teacherId(), p.day(), p.periodId())
                    .isTrue();
            assertThat(groupSlots.add(card.groupKey() + ":" + p.day() + ":" + p.periodId()))
                    .as("group %s double-booked at %s p%s", card.groupKey(), p.day(), p.periodId())
                    .isTrue();
        }
        assertThat(result.placed()).isEqualTo(80);
    }

    @Test
    void respectsTeacherUnavailability() {
        List<CardSpec> cards = List.of(new CardSpec(1, 100, "g1", 10, 5, false, false));
        List<Unavailable> unavailable = new ArrayList<>();
        // teacher 100 unavailable all Monday
        for (long p = 1; p <= 8; p++) {
            unavailable.add(new Unavailable(100, "MON", p));
        }
        Result result = generator.generate(new Request(cards, slots(8), unavailable, List.of(), List.of(), 3));

        assertThat(result.placed()).isEqualTo(5);
        assertThat(result.placements()).noneMatch(p -> p.day().equals("MON"));
    }

    @Test
    void keepsPinnedPlacementsExactlyWhereTheyAre() {
        List<CardSpec> cards = List.of(new CardSpec(1, 100, "g1", 10, 3, false, false));
        List<Placement> pinned = List.of(new Placement(1, "WED", 4, true));
        Result result = generator.generate(new Request(cards, slots(8), List.of(), List.of(), pinned, 5));

        assertThat(result.placed()).isEqualTo(3);
        assertThat(result.placements())
                .filteredOn(Placement::pinned)
                .containsExactly(new Placement(1, "WED", 4, true));
    }

    @Test
    void spreadsSubjectAcrossDaysWhenDoublesNotAllowed() {
        // 5 periods/week over 5 days: one per day is the only zero-penalty layout
        List<CardSpec> cards = List.of(new CardSpec(1, 100, "g1", 10, 5, false, false));
        Result result = generator.generate(new Request(cards, slots(8), List.of(), List.of(), List.of(), 11));

        Map<String, Long> byDay = new HashMap<>();
        result.placements().forEach(p -> byDay.merge(p.day(), 1L, Long::sum));
        assertThat(byDay).hasSize(5);
        assertThat(byDay.values()).allMatch(count -> count == 1);
    }

    @Test
    void reportsUnplaceableLessonsAsIssues() {
        // group g1 has only 40 slots but 45 required lessons for the same group
        List<CardSpec> cards = List.of(
                new CardSpec(1, 100, "g1", 10, 25, false, false),
                new CardSpec(2, 101, "g1", 11, 20, false, false));
        Result result = generator.generate(new Request(cards, slots(8), List.of(), List.of(), List.of(), 13));

        assertThat(result.required()).isEqualTo(45);
        assertThat(result.placed()).isEqualTo(40);
        assertThat(result.issues()).isNotEmpty();
        assertThat(result.score()).isLessThan(100);
    }

    @Test
    void isDeterministicForSameSeed() {
        List<CardSpec> cards = List.of(
                new CardSpec(1, 100, "g1", 10, 5, false, false),
                new CardSpec(2, 101, "g1", 11, 5, false, false),
                new CardSpec(3, 100, "g2", 10, 5, false, false));
        Request request = new Request(cards, slots(8), List.of(), List.of(), List.of(), 99);

        assertThat(generator.generate(request).placements())
                .isEqualTo(generator.generate(request).placements());
    }

    @Test
    void avoidsMustNotPairsInSameSlotWhenPossible() {
        // two groups, distinct teachers, subjects 10 and 11 must not collide
        List<CardSpec> cards = List.of(
                new CardSpec(1, 100, "g1", 10, 3, false, false),
                new CardSpec(2, 101, "g2", 11, 3, false, false));
        Result result = generator.generate(new Request(cards, slots(8), List.of(),
                List.of(new MustNotPair(10, 11)), List.of(), 21));

        Set<String> subject10Slots = new HashSet<>();
        Set<String> subject11Slots = new HashSet<>();
        for (Placement p : result.placements()) {
            (p.cardId() == 1 ? subject10Slots : subject11Slots).add(p.day() + ":" + p.periodId());
        }
        assertThat(subject10Slots).doesNotContainAnyElementsOf(subject11Slots);
    }
}
