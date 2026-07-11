package com.school.web.timetable;

import com.school.domain.core.SchoolClass;
import com.school.domain.core.Term;
import com.school.domain.staff.Staff;
import com.school.domain.timetable.LessonCard;
import com.school.domain.timetable.Period;
import com.school.domain.timetable.Room;
import com.school.domain.timetable.SubjectRelationship;
import com.school.domain.timetable.Substitution;
import com.school.domain.timetable.TeacherConstraint;
import com.school.domain.timetable.TimetableSlot;
import com.school.domain.timetable.TimetableVersion;
import com.school.repository.academic.SubjectRepository;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.StreamRepository;
import com.school.repository.core.TermRepository;
import com.school.repository.staff.StaffRepository;
import com.school.repository.timetable.LessonCardRepository;
import com.school.repository.timetable.PeriodRepository;
import com.school.repository.timetable.RoomRepository;
import com.school.repository.timetable.SubjectRelationshipRepository;
import com.school.repository.timetable.SubstitutionRepository;
import com.school.repository.timetable.TeacherConstraintRepository;
import com.school.repository.timetable.TimetableSlotRepository;
import com.school.repository.timetable.TimetableVersionRepository;
import com.school.service.timetable.TimetableService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/timetable")
public class TimetableController {

    private final TimetableService timetableService;
    private final PeriodRepository periodRepository;
    private final RoomRepository roomRepository;
    private final LessonCardRepository lessonCardRepository;
    private final TeacherConstraintRepository teacherConstraintRepository;
    private final SubjectRelationshipRepository subjectRelationshipRepository;
    private final TimetableVersionRepository versionRepository;
    private final TimetableSlotRepository slotRepository;
    private final SubstitutionRepository substitutionRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;
    private final StaffRepository staffRepository;
    private final SubjectRepository subjectRepository;
    private final TermRepository termRepository;

    public TimetableController(TimetableService timetableService, PeriodRepository periodRepository,
                               RoomRepository roomRepository, LessonCardRepository lessonCardRepository,
                               TeacherConstraintRepository teacherConstraintRepository,
                               SubjectRelationshipRepository subjectRelationshipRepository,
                               TimetableVersionRepository versionRepository, TimetableSlotRepository slotRepository,
                               SubstitutionRepository substitutionRepository,
                               SchoolClassRepository schoolClassRepository, StreamRepository streamRepository,
                               StaffRepository staffRepository, SubjectRepository subjectRepository,
                               TermRepository termRepository) {
        this.timetableService = timetableService;
        this.periodRepository = periodRepository;
        this.roomRepository = roomRepository;
        this.lessonCardRepository = lessonCardRepository;
        this.teacherConstraintRepository = teacherConstraintRepository;
        this.subjectRelationshipRepository = subjectRelationshipRepository;
        this.versionRepository = versionRepository;
        this.slotRepository = slotRepository;
        this.substitutionRepository = substitutionRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
        this.staffRepository = staffRepository;
        this.subjectRepository = subjectRepository;
        this.termRepository = termRepository;
    }

    @ModelAttribute("classes")
    public List<SchoolClass> classes() {
        return schoolClassRepository.findAllByOrderByLevelOrder();
    }

    @ModelAttribute("teachers")
    public List<Staff> teachers() {
        return staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE).stream()
                .filter(s -> s.getEmploymentType() == Staff.EmploymentType.TEACHING)
                .toList();
    }

    @ModelAttribute("allDays")
    public List<String> allDays() {
        return Period.ALL_DAYS;
    }

    // ----- Period setup -----

    @GetMapping("/setup")
    public String setup(@RequestParam(defaultValue = "periods") String tab, Model model) {
        model.addAttribute("tab", tab);
        model.addAttribute("periods", periodRepository.findAllByOrderByPosition());
        model.addAttribute("rooms", roomRepository.findAllByOrderByName());
        return "timetable/setup";
    }

    @PostMapping("/setup/preset")
    public String applyPreset(@RequestParam String preset, RedirectAttributes redirect) {
        periodRepository.deleteAll();
        if (!"custom".equals(preset)) {
            int lessons = "7".equals(preset) ? 7 : 8;
            LocalTime time = LocalTime.of(8, 20);
            int position = 0;
            int lessonNo = 0;
            while (lessonNo < lessons) {
                boolean breakSlot = position == 2 || position == 5;
                boolean lunchSlot = position == 8;
                Period period = new Period();
                period.setPosition(position);
                if (lunchSlot) {
                    period.setLabel("Lunch");
                    period.setType(Period.Type.LUNCH);
                    period.setStartTime(time);
                    time = time.plusMinutes(60);
                } else if (breakSlot) {
                    period.setLabel("Break");
                    period.setType(Period.Type.BREAK);
                    period.setStartTime(time);
                    time = time.plusMinutes(20);
                } else {
                    lessonNo++;
                    period.setLabel("Period " + lessonNo);
                    period.setType(Period.Type.LESSON);
                    period.setStartTime(time);
                    time = time.plusMinutes(35);
                }
                period.setEndTime(time);
                periodRepository.save(period);
                position++;
            }
        }
        redirect.addFlashAttribute("toast", "Period preset applied");
        return "redirect:/timetable/setup";
    }

    @PostMapping("/periods")
    public String addPeriod(@RequestParam String label, @RequestParam String startTime,
                            @RequestParam String endTime, @RequestParam Period.Type type,
                            @RequestParam(name = "days", required = false) List<String> days,
                            RedirectAttributes redirect) {
        Period period = new Period();
        period.setLabel(label);
        period.setStartTime(LocalTime.parse(startTime));
        period.setEndTime(LocalTime.parse(endTime));
        period.setType(type);
        period.setPosition(periodRepository.findAllByOrderByPosition().size());
        period.setDays(days != null && !days.isEmpty() ? String.join(",", days)
                : "MON,TUE,WED,THU,FRI");
        periodRepository.save(period);
        redirect.addFlashAttribute("toast", "Period added");
        return "redirect:/timetable/setup";
    }

    @PostMapping("/periods/{id}/delete")
    public String deletePeriod(@PathVariable Long id, RedirectAttributes redirect) {
        periodRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Period removed");
        return "redirect:/timetable/setup";
    }

    @PostMapping("/rooms")
    public String addRoom(@RequestParam String name, @RequestParam(required = false) Integer capacity,
                          RedirectAttributes redirect) {
        Room room = new Room();
        room.setName(name);
        room.setCapacity(capacity);
        roomRepository.save(room);
        redirect.addFlashAttribute("toast", "Room added");
        return "redirect:/timetable/setup?tab=rooms";
    }

    @PostMapping("/rooms/{id}/delete")
    public String deleteRoom(@PathVariable Long id, RedirectAttributes redirect) {
        roomRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Room removed");
        return "redirect:/timetable/setup?tab=rooms";
    }

    // ----- Lesson cards -----

    @GetMapping("/lesson-cards")
    public String lessonCards(@RequestParam(required = false) Long teacherId,
                              @RequestParam(required = false) Long classId,
                              @RequestParam(required = false) String q,
                              Model model) {
        Term term = currentTerm();
        List<LessonCard> cards = lessonCardRepository.findByTerm(term.getId()).stream()
                .filter(c -> teacherId == null || c.getTeacher().getId().equals(teacherId))
                .filter(c -> classId == null || c.getSchoolClass().getId().equals(classId))
                .filter(c -> q == null || q.isBlank()
                        || c.getTeacher().getName().toLowerCase().contains(q.toLowerCase())
                        || c.getSubject().getName().toLowerCase().contains(q.toLowerCase()))
                .sorted(java.util.Comparator.comparing((LessonCard c) -> c.getTeacher().getName())
                        .thenComparing(c -> c.getSubject().getName()))
                .toList();
        model.addAttribute("cards", cards);
        model.addAttribute("term", term);
        model.addAttribute("subjects", subjectRepository.findAllByOrderByName());
        model.addAttribute("rooms", roomRepository.findAllByOrderByName());
        model.addAttribute("streams", streamRepository.findAll());
        return "timetable/lesson-cards";
    }

    @PostMapping("/lesson-cards")
    public String addLessonCard(@RequestParam Long teacherId, @RequestParam Long subjectId,
                                @RequestParam Long classId, @RequestParam(required = false) Long streamId,
                                @RequestParam int periodsPerWeek,
                                @RequestParam(defaultValue = "false") boolean allowDouble,
                                @RequestParam(defaultValue = "NORMAL") LessonCard.Priority priority,
                                @RequestParam(required = false) Long roomId,
                                RedirectAttributes redirect) {
        LessonCard card = new LessonCard();
        card.setTeacher(staffRepository.getReferenceById(teacherId));
        card.setSubject(subjectRepository.getReferenceById(subjectId));
        card.setSchoolClass(schoolClassRepository.getReferenceById(classId));
        card.setStream(streamId != null ? streamRepository.getReferenceById(streamId) : null);
        card.setTerm(currentTerm());
        card.setPeriodsPerWeek(periodsPerWeek);
        card.setAllowDouble(allowDouble);
        card.setPriority(priority);
        card.setRoom(roomId != null ? roomRepository.getReferenceById(roomId) : null);
        lessonCardRepository.save(card);
        redirect.addFlashAttribute("toast", "Lesson card added");
        return "redirect:/timetable/lesson-cards";
    }

    @PostMapping("/lesson-cards/{id}/delete")
    public String deleteLessonCard(@PathVariable Long id, RedirectAttributes redirect) {
        lessonCardRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Lesson card removed");
        return "redirect:/timetable/lesson-cards";
    }

    // ----- Constraints & relationships -----

    @GetMapping("/constraints")
    public String constraints(Model model) {
        model.addAttribute("constraints", teacherConstraintRepository.findAllByOrderByTeacherId());
        model.addAttribute("relationships", subjectRelationshipRepository.findAllByOrderById());
        model.addAttribute("periods", timetableService.lessonPeriods());
        model.addAttribute("subjects", subjectRepository.findAllByOrderByName());
        return "timetable/constraints";
    }

    @PostMapping("/constraints")
    public String addConstraint(@RequestParam Long teacherId, @RequestParam String day,
                                @RequestParam Long periodId, RedirectAttributes redirect) {
        TeacherConstraint constraint = new TeacherConstraint();
        constraint.setTeacher(staffRepository.getReferenceById(teacherId));
        constraint.setDay(day);
        constraint.setPeriod(periodRepository.getReferenceById(periodId));
        teacherConstraintRepository.save(constraint);
        redirect.addFlashAttribute("toast", "Unavailability added");
        return "redirect:/timetable/constraints";
    }

    @PostMapping("/constraints/{id}/delete")
    public String deleteConstraint(@PathVariable Long id, RedirectAttributes redirect) {
        teacherConstraintRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Unavailability removed");
        return "redirect:/timetable/constraints";
    }

    @PostMapping("/relationships")
    public String addRelationship(@RequestParam Long subjectAId, @RequestParam Long subjectBId,
                                  @RequestParam SubjectRelationship.Type type, RedirectAttributes redirect) {
        SubjectRelationship relationship = new SubjectRelationship();
        relationship.setSubjectA(subjectRepository.getReferenceById(subjectAId));
        relationship.setSubjectB(subjectRepository.getReferenceById(subjectBId));
        relationship.setType(type);
        subjectRelationshipRepository.save(relationship);
        redirect.addFlashAttribute("toast", "Relationship added");
        return "redirect:/timetable/constraints";
    }

    @PostMapping("/relationships/{id}/delete")
    public String deleteRelationship(@PathVariable Long id, RedirectAttributes redirect) {
        subjectRelationshipRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Relationship removed");
        return "redirect:/timetable/constraints";
    }

    // ----- Generate -----

    @GetMapping("/generate")
    public String generatePage(Model model) {
        Term term = currentTerm();
        model.addAttribute("term", term);
        model.addAttribute("cardCount", lessonCardRepository.countByTermId(term.getId()));
        model.addAttribute("periodCount", timetableService.lessonPeriods().size());
        model.addAttribute("versions", versionRepository.findAllByOrderByGeneratedAtDesc());
        model.addAttribute("slotCounts", versionRepository.findAllByOrderByGeneratedAtDesc().stream()
                .collect(Collectors.toMap(TimetableVersion::getId,
                        v -> slotRepository.countByVersionId(v.getId()))));
        return "timetable/generate";
    }

    @PostMapping("/generate")
    public String generate(@RequestParam String name, RedirectAttributes redirect) {
        Term term = currentTerm();
        if (lessonCardRepository.countByTermId(term.getId()) == 0) {
            redirect.addFlashAttribute("toast", "No lesson cards defined for the current term");
            return "redirect:/timetable/generate";
        }
        TimetableVersion version = timetableService.generate(
                name.isBlank() ? term.getName() + " " + term.getAcademicYear().getYear() + " - Timetable" : name,
                term.getId());
        redirect.addFlashAttribute("toast", "Timetable generated — score " + version.getScore() + "%");
        return "redirect:/timetable/view?id=" + version.getId();
    }

    @PostMapping("/regenerate")
    public String regenerate(@RequestParam Long versionId,
                             @RequestParam(name = "classIds", required = false) List<Long> classIds,
                             @RequestParam(defaultValue = "false") boolean keepPinned,
                             RedirectAttributes redirect) {
        if (classIds == null || classIds.isEmpty()) {
            redirect.addFlashAttribute("toast", "Select at least one class to regenerate");
            return "redirect:/timetable/generate";
        }
        TimetableVersion version = timetableService.regeneratePartial(versionId,
                new HashSet<>(classIds), keepPinned);
        redirect.addFlashAttribute("toast", "Partial regeneration done — score " + version.getScore() + "%");
        return "redirect:/timetable/view?id=" + version.getId();
    }

    @PostMapping("/versions/{id}/delete")
    public String deleteVersion(@PathVariable Long id, RedirectAttributes redirect) {
        slotRepository.deleteByVersionId(id);
        versionRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Version deleted");
        return "redirect:/timetable/generate";
    }

    @PostMapping("/versions/{id}/publish")
    public String publishVersion(@PathVariable Long id, RedirectAttributes redirect) {
        TimetableVersion version = versionRepository.findById(id).orElseThrow();
        version.setStatus(TimetableVersion.Status.PUBLISHED);
        versionRepository.save(version);
        redirect.addFlashAttribute("toast", "Version published");
        return "redirect:/timetable/generate";
    }

    // ----- View -----

    @GetMapping("/view")
    public String view(@RequestParam(required = false) Long id,
                       @RequestParam(defaultValue = "class") String tab,
                       @RequestParam(required = false) Long classId,
                       @RequestParam(required = false) Long streamId,
                       @RequestParam(required = false) Long teacherId,
                       @RequestParam(defaultValue = "MON") String day,
                       Model model) {
        List<TimetableVersion> versions = versionRepository.findAllByOrderByGeneratedAtDesc();
        model.addAttribute("versions", versions);
        TimetableVersion version = id != null
                ? versionRepository.findById(id).orElse(null)
                : versions.isEmpty() ? null : versions.get(0);
        model.addAttribute("version", version);
        model.addAttribute("tab", tab);
        model.addAttribute("day", day);
        model.addAttribute("periods", timetableService.lessonPeriods());
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedStreamId", streamId);
        model.addAttribute("selectedTeacherId", teacherId);
        if (classId != null) {
            model.addAttribute("streams", streamRepository.findBySchoolClassIdOrderByName(classId));
        }
        if (version == null) {
            return "timetable/view";
        }
        List<TimetableSlot> slots = slotRepository.findByVersion(version.getId());
        switch (tab) {
            case "class" -> {
                if (classId != null) {
                    model.addAttribute("grid", grid(slots.stream()
                            .filter(s -> s.getLessonCard().getSchoolClass().getId().equals(classId))
                            .filter(s -> streamId == null || (s.getLessonCard().getStream() != null
                                    && s.getLessonCard().getStream().getId().equals(streamId)))
                            .toList()));
                }
            }
            case "teacher" -> {
                if (teacherId != null) {
                    model.addAttribute("grid", grid(slots.stream()
                            .filter(s -> s.getLessonCard().getTeacher().getId().equals(teacherId))
                            .toList()));
                }
            }
            case "master" -> {
                Map<String, Map<Long, TimetableSlot>> master = new java.util.TreeMap<>();
                for (TimetableSlot slot : slots) {
                    if (slot.getDay().equals(day)) {
                        master.computeIfAbsent(slot.getLessonCard().groupLabel(), k -> new java.util.HashMap<>())
                                .put(slot.getPeriod().getId(), slot);
                    }
                }
                model.addAttribute("master", master);
            }
            case "workload" -> {
                List<TimetableService.WorkloadRow> workload =
                        timetableService.workload(version.getId(), version.getTerm().getId());
                model.addAttribute("workload", workload);
                model.addAttribute("avgUtilization", workload.isEmpty() ? 0
                        : Math.round(workload.stream().mapToDouble(TimetableService.WorkloadRow::utilization)
                                .average().orElse(0) * 10) / 10.0);
                workload.stream().max(java.util.Comparator.comparingInt(TimetableService.WorkloadRow::placed))
                        .ifPresent(w -> model.addAttribute("busiest", w));
                workload.stream().min(java.util.Comparator.comparingInt(TimetableService.WorkloadRow::placed))
                        .ifPresent(w -> model.addAttribute("lightest", w));
            }
            case "room" -> {
                Map<String, Map<Long, List<TimetableSlot>>> byRoom = slots.stream()
                        .filter(s -> s.getRoom() != null && s.getDay().equals(day))
                        .collect(Collectors.groupingBy(s -> s.getRoom().getName(),
                                java.util.TreeMap::new,
                                Collectors.groupingBy(s -> s.getPeriod().getId())));
                model.addAttribute("byRoom", byRoom);
            }
            case "quality" -> model.addAttribute("quality", timetableService.quality(version.getId()));
            default -> { }
        }
        return "timetable/view";
    }

    /** day -> periodId -> slot */
    private Map<String, Map<Long, TimetableSlot>> grid(List<TimetableSlot> slots) {
        Map<String, Map<Long, TimetableSlot>> grid = new java.util.HashMap<>();
        for (TimetableSlot slot : slots) {
            grid.computeIfAbsent(slot.getDay(), k -> new java.util.HashMap<>())
                    .put(slot.getPeriod().getId(), slot);
        }
        return grid;
    }

    // ----- Edit (drag & drop) -----

    @GetMapping("/edit")
    public String edit(@RequestParam(required = false) Long id,
                       @RequestParam(required = false) Long classId,
                       @RequestParam(required = false) Long streamId,
                       Model model) {
        List<TimetableVersion> versions = versionRepository.findAllByOrderByGeneratedAtDesc();
        model.addAttribute("versions", versions);
        TimetableVersion version = id != null
                ? versionRepository.findById(id).orElse(null)
                : versions.isEmpty() ? null : versions.get(0);
        model.addAttribute("version", version);
        model.addAttribute("periods", timetableService.lessonPeriods());
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedStreamId", streamId);
        if (classId != null) {
            model.addAttribute("streams", streamRepository.findBySchoolClassIdOrderByName(classId));
        }
        if (version != null && classId != null) {
            model.addAttribute("grid", grid(slotRepository.findByVersion(version.getId()).stream()
                    .filter(s -> s.getLessonCard().getSchoolClass().getId().equals(classId))
                    .filter(s -> streamId == null || (s.getLessonCard().getStream() != null
                            && s.getLessonCard().getStream().getId().equals(streamId)))
                    .toList()));
        }
        return "timetable/edit";
    }

    @PostMapping("/edit/move")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> move(@RequestParam Long slotId, @RequestParam String day,
                                                    @RequestParam Long periodId) {
        TimetableSlot slot = slotRepository.findById(slotId).orElseThrow();
        List<TimetableSlot> versionSlots = slotRepository.findByVersion(slot.getVersion().getId());
        Long teacherId = slot.getLessonCard().getTeacher().getId();
        String groupKey = slot.getLessonCard().groupKey();
        for (TimetableSlot other : versionSlots) {
            if (other.getId().equals(slotId) || !other.getDay().equals(day)
                    || !other.getPeriod().getId().equals(periodId)) {
                continue;
            }
            if (other.getLessonCard().getTeacher().getId().equals(teacherId)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false,
                        "error", "Teacher already has a lesson in that slot"));
            }
            if (other.getLessonCard().groupKey().equals(groupKey)) {
                return ResponseEntity.badRequest().body(Map.of("ok", false,
                        "error", "Class already has a lesson in that slot"));
            }
        }
        slot.setDay(day);
        slot.setPeriod(periodRepository.getReferenceById(periodId));
        slotRepository.save(slot);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/edit/pin")
    @ResponseBody
    public Map<String, Object> pin(@RequestParam Long slotId, @RequestParam boolean pinned) {
        TimetableSlot slot = slotRepository.findById(slotId).orElseThrow();
        slot.setPinned(pinned);
        slotRepository.save(slot);
        return Map.of("ok", true, "pinned", pinned);
    }

    @PostMapping("/edit/remove")
    @ResponseBody
    public Map<String, Object> remove(@RequestParam Long slotId) {
        slotRepository.deleteById(slotId);
        return Map.of("ok", true);
    }

    // ----- Substitutions -----

    @GetMapping("/substitutions")
    public String substitutions(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                @RequestParam(required = false) Long teacherId,
                                Model model) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        String day = dayCode(effectiveDate);
        model.addAttribute("date", effectiveDate);
        model.addAttribute("dayCode", day);
        model.addAttribute("selectedTeacherId", teacherId);
        model.addAttribute("recent", substitutionRepository.findTop50ByOrderByDateDesc());

        List<TimetableVersion> versions = versionRepository.findAllByOrderByGeneratedAtDesc();
        if (teacherId != null && !versions.isEmpty() && day != null) {
            TimetableVersion version = versions.get(0);
            List<TimetableSlot> slots = slotRepository.findByVersion(version.getId());
            List<TimetableSlot> affected = slots.stream()
                    .filter(s -> s.getDay().equals(day)
                            && s.getLessonCard().getTeacher().getId().equals(teacherId))
                    .sorted(java.util.Comparator.comparing(s -> s.getPeriod().getPosition()))
                    .toList();
            model.addAttribute("affected", affected);
            // teachers free per affected slot
            Map<Long, List<Staff>> freeTeachers = new java.util.HashMap<>();
            for (TimetableSlot slot : affected) {
                Set<Long> busy = slots.stream()
                        .filter(s -> s.getDay().equals(day) && s.getPeriod().getId().equals(slot.getPeriod().getId()))
                        .map(s -> s.getLessonCard().getTeacher().getId())
                        .collect(Collectors.toSet());
                freeTeachers.put(slot.getId(), teachers().stream()
                        .filter(t -> !busy.contains(t.getId()) && !t.getId().equals(teacherId))
                        .toList());
            }
            model.addAttribute("freeTeachers", freeTeachers);
        }
        return "timetable/substitutions";
    }

    @PostMapping("/substitutions")
    public String addSubstitution(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                  @RequestParam Long slotId, @RequestParam Long substituteTeacherId,
                                  @RequestParam(required = false) String remarks,
                                  RedirectAttributes redirect) {
        Substitution substitution = new Substitution();
        substitution.setDate(date);
        substitution.setSlot(slotRepository.getReferenceById(slotId));
        substitution.setSubstituteTeacher(staffRepository.getReferenceById(substituteTeacherId));
        substitution.setRemarks(remarks);
        substitutionRepository.save(substitution);
        redirect.addFlashAttribute("toast", "Substitution saved");
        return "redirect:/timetable/substitutions?date=" + date;
    }

    @PostMapping("/substitutions/{id}/delete")
    public String deleteSubstitution(@PathVariable Long id, RedirectAttributes redirect) {
        substitutionRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Substitution removed");
        return "redirect:/timetable/substitutions";
    }

    private String dayCode(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return switch (dow) {
            case MONDAY -> "MON";
            case TUESDAY -> "TUE";
            case WEDNESDAY -> "WED";
            case THURSDAY -> "THU";
            case FRIDAY -> "FRI";
            default -> null;
        };
    }

    private Term currentTerm() {
        return termRepository.findFirstByCurrentTrue().orElseThrow(
                () -> new IllegalStateException("No current term configured"));
    }
}
