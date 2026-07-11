package com.school.service.timetable;

import com.school.domain.core.Term;
import com.school.domain.staff.Staff;
import com.school.domain.timetable.LessonCard;
import com.school.domain.timetable.Period;
import com.school.domain.timetable.SubjectRelationship;
import com.school.domain.timetable.TimetableSlot;
import com.school.domain.timetable.TimetableVersion;
import com.school.repository.core.TermRepository;
import com.school.repository.timetable.LessonCardRepository;
import com.school.repository.timetable.PeriodRepository;
import com.school.repository.timetable.SubjectRelationshipRepository;
import com.school.repository.timetable.TeacherConstraintRepository;
import com.school.repository.timetable.TimetableSlotRepository;
import com.school.repository.timetable.TimetableVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TimetableService {

    public record WorkloadRow(Staff teacher, Set<String> subjects, Set<String> groups,
                              int allocated, int placed, double utilization, Map<String, Long> perDay) {}

    public record QualityReport(int idleGaps, int sameSlotMonotony, int longRuns,
                                List<String> issues, List<CompactnessRow> compactness) {}

    public record CompactnessRow(String teacher, long lessons, int idleGaps, long busiestDay,
                                 Map<String, Long> perDay) {}

    private final TimetableGenerator generator = new TimetableGenerator();

    private final PeriodRepository periodRepository;
    private final LessonCardRepository lessonCardRepository;
    private final TeacherConstraintRepository teacherConstraintRepository;
    private final SubjectRelationshipRepository subjectRelationshipRepository;
    private final TimetableVersionRepository versionRepository;
    private final TimetableSlotRepository slotRepository;
    private final TermRepository termRepository;

    public TimetableService(PeriodRepository periodRepository, LessonCardRepository lessonCardRepository,
                            TeacherConstraintRepository teacherConstraintRepository,
                            SubjectRelationshipRepository subjectRelationshipRepository,
                            TimetableVersionRepository versionRepository, TimetableSlotRepository slotRepository,
                            TermRepository termRepository) {
        this.periodRepository = periodRepository;
        this.lessonCardRepository = lessonCardRepository;
        this.teacherConstraintRepository = teacherConstraintRepository;
        this.subjectRelationshipRepository = subjectRelationshipRepository;
        this.versionRepository = versionRepository;
        this.slotRepository = slotRepository;
        this.termRepository = termRepository;
    }

    public List<Period> lessonPeriods() {
        return periodRepository.findByTypeOrderByPosition(Period.Type.LESSON);
    }

    /** All day/period lesson slots in the school week. */
    private List<TimetableGenerator.SlotKey> weekSlots() {
        List<TimetableGenerator.SlotKey> slots = new ArrayList<>();
        for (Period period : lessonPeriods()) {
            for (String day : Period.ALL_DAYS) {
                if (period.activeOn(day)) {
                    slots.add(new TimetableGenerator.SlotKey(day, period.getId()));
                }
            }
        }
        return slots;
    }

    private TimetableGenerator.Request buildRequest(Long termId, List<TimetableGenerator.Placement> pinned) {
        List<TimetableGenerator.CardSpec> cards = lessonCardRepository.findByTerm(termId).stream()
                .map(card -> new TimetableGenerator.CardSpec(card.getId(), card.getTeacher().getId(),
                        card.groupKey(), card.getSubject().getId(), card.getPeriodsPerWeek(),
                        card.isAllowDouble(), card.getPriority() == LessonCard.Priority.HIGH))
                .toList();
        List<TimetableGenerator.Unavailable> unavailability = teacherConstraintRepository.findAllByOrderByTeacherId()
                .stream()
                .map(c -> new TimetableGenerator.Unavailable(c.getTeacher().getId(), c.getDay(),
                        c.getPeriod().getId()))
                .toList();
        List<TimetableGenerator.MustNotPair> mustNot = subjectRelationshipRepository.findAllByOrderById().stream()
                .filter(r -> r.getType() == SubjectRelationship.Type.MUST_NOT)
                .map(r -> new TimetableGenerator.MustNotPair(r.getSubjectA().getId(), r.getSubjectB().getId()))
                .toList();
        return new TimetableGenerator.Request(cards, weekSlots(), unavailability, mustNot, pinned,
                System.nanoTime());
    }

    @Transactional
    public TimetableVersion generate(String name, Long termId) {
        TimetableGenerator.Result result = generator.generate(buildRequest(termId, List.of()));

        Term term = termRepository.findById(termId).orElseThrow();
        TimetableVersion version = new TimetableVersion();
        version.setName(name);
        version.setTerm(term);
        version.setScore(BigDecimal.valueOf(result.score()));
        version = versionRepository.save(version);
        persistPlacements(version, result.placements());
        return version;
    }

    /**
     * Regenerates only the selected classes in an existing version. Slots of
     * unselected classes — and pinned slots of selected classes — are kept
     * exactly where they are (fed to the generator as pinned placements).
     */
    @Transactional
    public TimetableVersion regeneratePartial(Long versionId, Set<Long> classIds, boolean keepPinned) {
        TimetableVersion version = versionRepository.findById(versionId).orElseThrow();
        List<TimetableSlot> existing = slotRepository.findByVersion(versionId);
        List<TimetableGenerator.Placement> pinned = existing.stream()
                .filter(slot -> {
                    boolean selected = classIds.contains(slot.getLessonCard().getSchoolClass().getId());
                    return !selected || (keepPinned && slot.isPinned());
                })
                .map(slot -> new TimetableGenerator.Placement(slot.getLessonCard().getId(), slot.getDay(),
                        slot.getPeriod().getId(), true))
                .toList();
        TimetableGenerator.Result result = generator.generate(
                buildRequest(version.getTerm().getId(), pinned));

        Map<String, Boolean> pinnedFlags = existing.stream()
                .collect(Collectors.toMap(
                        s -> s.getLessonCard().getId() + ":" + s.getDay() + ":" + s.getPeriod().getId(),
                        TimetableSlot::isPinned, (a, b) -> a || b));
        slotRepository.deleteByVersionId(versionId);
        slotRepository.flush();
        persistPlacements(version, result.placements(), pinnedFlags);
        version.setScore(BigDecimal.valueOf(result.score()));
        return version;
    }

    private void persistPlacements(TimetableVersion version, List<TimetableGenerator.Placement> placements) {
        persistPlacements(version, placements, Map.of());
    }

    private void persistPlacements(TimetableVersion version, List<TimetableGenerator.Placement> placements,
                                   Map<String, Boolean> pinnedFlags) {
        Map<Long, Period> periods = periodRepository.findAll().stream()
                .collect(Collectors.toMap(Period::getId, Function.identity()));
        Map<Long, LessonCard> cards = lessonCardRepository
                .findByTerm(version.getTerm().getId()).stream()
                .collect(Collectors.toMap(LessonCard::getId, Function.identity()));
        for (TimetableGenerator.Placement placement : placements) {
            LessonCard card = cards.get(placement.cardId());
            if (card == null) {
                continue;
            }
            TimetableSlot slot = new TimetableSlot();
            slot.setVersion(version);
            slot.setLessonCard(card);
            slot.setDay(placement.day());
            slot.setPeriod(periods.get(placement.periodId()));
            slot.setRoom(card.getRoom());
            String key = placement.cardId() + ":" + placement.day() + ":" + placement.periodId();
            slot.setPinned(pinnedFlags.getOrDefault(key, false));
            slotRepository.save(slot);
        }
    }

    @Transactional(readOnly = true)
    public List<WorkloadRow> workload(Long versionId, Long termId) {
        List<TimetableSlot> slots = slotRepository.findByVersion(versionId);
        List<LessonCard> cards = lessonCardRepository.findByTerm(termId);

        Map<Long, List<LessonCard>> cardsByTeacher = cards.stream()
                .collect(Collectors.groupingBy(c -> c.getTeacher().getId()));
        Map<Long, List<TimetableSlot>> slotsByTeacher = slots.stream()
                .collect(Collectors.groupingBy(s -> s.getLessonCard().getTeacher().getId()));

        List<WorkloadRow> rows = new ArrayList<>();
        for (Map.Entry<Long, List<LessonCard>> entry : cardsByTeacher.entrySet()) {
            List<LessonCard> teacherCards = entry.getValue();
            Staff teacher = teacherCards.get(0).getTeacher();
            int allocated = teacherCards.stream().mapToInt(LessonCard::getPeriodsPerWeek).sum();
            List<TimetableSlot> teacherSlots = slotsByTeacher.getOrDefault(entry.getKey(), List.of());
            Map<String, Long> perDay = new TreeMap<>(Comparator.comparingInt(Period.ALL_DAYS::indexOf));
            Period.ALL_DAYS.forEach(day -> perDay.put(day, 0L));
            teacherSlots.forEach(s -> perDay.merge(s.getDay(), 1L, Long::sum));
            rows.add(new WorkloadRow(teacher,
                    teacherCards.stream().map(c -> c.getSubject().getName()).collect(Collectors.toCollection(java.util.LinkedHashSet::new)),
                    teacherCards.stream().map(LessonCard::groupLabel).collect(Collectors.toCollection(java.util.LinkedHashSet::new)),
                    allocated, teacherSlots.size(),
                    allocated == 0 ? 0 : Math.round(1000.0 * teacherSlots.size() / allocated) / 10.0,
                    perDay));
        }
        rows.sort(Comparator.comparing(r -> r.teacher().getName()));
        return rows;
    }

    @Transactional(readOnly = true)
    public QualityReport quality(Long versionId) {
        List<TimetableSlot> slots = slotRepository.findByVersion(versionId);
        List<Period> lessonPeriods = lessonPeriods();
        Map<Long, Integer> periodPosition = new HashMap<>();
        for (int i = 0; i < lessonPeriods.size(); i++) {
            periodPosition.put(lessonPeriods.get(i).getId(), i);
        }

        Map<Long, List<TimetableSlot>> byTeacher = slots.stream()
                .collect(Collectors.groupingBy(s -> s.getLessonCard().getTeacher().getId()));

        int totalIdleGaps = 0;
        int longRuns = 0;
        List<CompactnessRow> compactness = new ArrayList<>();
        for (List<TimetableSlot> teacherSlots : byTeacher.values()) {
            Staff teacher = teacherSlots.get(0).getLessonCard().getTeacher();
            int teacherGaps = 0;
            Map<String, Long> perDay = new TreeMap<>(Comparator.comparingInt(Period.ALL_DAYS::indexOf));
            Period.ALL_DAYS.forEach(day -> perDay.put(day, 0L));
            for (String day : Period.ALL_DAYS) {
                List<Integer> positions = teacherSlots.stream()
                        .filter(s -> s.getDay().equals(day))
                        .map(s -> periodPosition.getOrDefault(s.getPeriod().getId(), 0))
                        .sorted()
                        .toList();
                perDay.put(day, (long) positions.size());
                if (positions.size() > 1) {
                    teacherGaps += positions.get(positions.size() - 1) - positions.get(0) + 1 - positions.size();
                }
                // consecutive runs longer than 4 lessons
                int run = 1;
                for (int i = 1; i < positions.size(); i++) {
                    run = positions.get(i) == positions.get(i - 1) + 1 ? run + 1 : 1;
                    if (run == 5) {
                        longRuns++;
                    }
                }
            }
            totalIdleGaps += teacherGaps;
            compactness.add(new CompactnessRow(teacher.getName(), teacherSlots.size(), teacherGaps,
                    perDay.values().stream().mapToLong(Long::longValue).max().orElse(0), perDay));
        }
        compactness.sort(Comparator.comparingInt(CompactnessRow::idleGaps).reversed());

        // same subject in the same period on 3+ days for one group
        Map<String, Set<String>> monotony = new HashMap<>();
        for (TimetableSlot slot : slots) {
            monotony.computeIfAbsent(
                    slot.getLessonCard().groupKey() + ":" + slot.getLessonCard().getSubject().getId()
                            + ":" + slot.getPeriod().getId(),
                    k -> new HashSet<>()).add(slot.getDay());
        }
        int sameSlotMonotony = (int) monotony.values().stream().filter(days -> days.size() >= 3).count();

        List<String> issues = new ArrayList<>();
        Map<Long, Integer> lessonSlotsPerTeacher = new HashMap<>();
        byTeacher.forEach((teacherId, list) -> lessonSlotsPerTeacher.put(teacherId, list.size()));
        lessonCardRepository.findByTerm(slots.isEmpty() ? 0L
                        : slots.get(0).getVersion().getTerm().getId()).stream()
                .collect(Collectors.groupingBy(c -> c.getTeacher(),
                        Collectors.summingInt(LessonCard::getPeriodsPerWeek)))
                .forEach((teacher, allocated) -> {
                    int placed = lessonSlotsPerTeacher.getOrDefault(teacher.getId(), 0);
                    if (placed < allocated) {
                        issues.add("Teacher " + teacher.getName() + " has " + allocated
                                + " lessons/week allocated but only " + placed + " placed — check availability");
                    }
                });

        return new QualityReport(totalIdleGaps, sameSlotMonotony, longRuns, issues, compactness);
    }
}
