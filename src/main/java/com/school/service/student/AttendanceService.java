package com.school.service.student;

import com.school.domain.staff.Staff;
import com.school.domain.staff.StaffAttendance;
import com.school.domain.student.Student;
import com.school.domain.student.StudentAttendance;
import com.school.repository.staff.StaffAttendanceRepository;
import com.school.repository.staff.StaffRepository;
import com.school.repository.student.StudentAttendanceRepository;
import com.school.repository.student.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    public record ReportRow(String ref, String name, String detail,
                            long present, long absent, long late) {
        public long total() {
            return present + absent + late;
        }

        public String presentRate() {
            return total() == 0 ? "—" : "%.1f%%".formatted(100.0 * present / total());
        }
    }

    private final StudentRepository studentRepository;
    private final StudentAttendanceRepository studentAttendanceRepository;
    private final StaffRepository staffRepository;
    private final StaffAttendanceRepository staffAttendanceRepository;

    public AttendanceService(StudentRepository studentRepository,
                             StudentAttendanceRepository studentAttendanceRepository,
                             StaffRepository staffRepository,
                             StaffAttendanceRepository staffAttendanceRepository) {
        this.studentRepository = studentRepository;
        this.studentAttendanceRepository = studentAttendanceRepository;
        this.staffRepository = staffRepository;
        this.staffAttendanceRepository = staffAttendanceRepository;
    }

    @Transactional(readOnly = true)
    public List<Student> classRoster(Long classId, Long streamId) {
        return streamId != null
                ? studentRepository.findByStatusAndSchoolClassIdAndStreamIdOrderByName(
                        Student.Status.ACTIVE, classId, streamId)
                : studentRepository.findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId);
    }

    @Transactional(readOnly = true)
    public Map<Long, StudentAttendance.Status> studentMarks(List<Student> roster, LocalDate date) {
        List<Long> ids = roster.stream().map(Student::getId).toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return studentAttendanceRepository.findByDateAndStudentIdIn(date, ids).stream()
                .collect(Collectors.toMap(a -> a.getStudent().getId(), StudentAttendance::getStatus));
    }

    @Transactional
    public void saveStudentMarks(Long classId, Long streamId, LocalDate date,
                                 Map<Long, StudentAttendance.Status> marks) {
        List<Student> roster = classRoster(classId, streamId);
        Map<Long, StudentAttendance> existing = studentAttendanceRepository
                .findByDateAndStudentIdIn(date, roster.stream().map(Student::getId).toList()).stream()
                .collect(Collectors.toMap(a -> a.getStudent().getId(), Function.identity()));
        for (Student student : roster) {
            StudentAttendance.Status status = marks.get(student.getId());
            if (status == null) {
                continue;
            }
            StudentAttendance record = existing.get(student.getId());
            if (record == null) {
                record = new StudentAttendance();
                record.setStudent(student);
                record.setDate(date);
            }
            record.setStatus(status);
            studentAttendanceRepository.save(record);
        }
    }

    @Transactional(readOnly = true)
    public List<ReportRow> studentReport(Long classId, LocalDate from, LocalDate to) {
        Map<Long, long[]> counts = tally(studentAttendanceRepository.summarize(classId, from, to));
        return studentRepository.findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId).stream()
                .map(s -> row(counts.get(s.getId()), s.getAdmNo(), s.getName(),
                        s.getStream() != null ? s.getStream().getName() : ""))
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, StudentAttendance.Status> staffMarks(LocalDate date) {
        return staffAttendanceRepository.findByDate(date).stream()
                .collect(Collectors.toMap(a -> a.getStaff().getId(), StaffAttendance::getStatus));
    }

    @Transactional
    public void saveStaffMarks(LocalDate date, Map<Long, StudentAttendance.Status> marks) {
        Map<Long, StaffAttendance> existing = staffAttendanceRepository.findByDate(date).stream()
                .collect(Collectors.toMap(a -> a.getStaff().getId(), Function.identity()));
        for (Staff staff : staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE)) {
            StudentAttendance.Status status = marks.get(staff.getId());
            if (status == null) {
                continue;
            }
            StaffAttendance record = existing.get(staff.getId());
            if (record == null) {
                record = new StaffAttendance();
                record.setStaff(staff);
                record.setDate(date);
            }
            record.setStatus(status);
            staffAttendanceRepository.save(record);
        }
    }

    @Transactional(readOnly = true)
    public List<ReportRow> staffReport(LocalDate from, LocalDate to) {
        Map<Long, long[]> counts = tally(staffAttendanceRepository.summarize(from, to));
        return staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE).stream()
                .map(s -> row(counts.get(s.getId()), s.getIdPassport(), s.getName(), s.getStaffRole()))
                .toList();
    }

    private Map<Long, long[]> tally(List<Object[]> rows) {
        Map<Long, long[]> counts = new HashMap<>();
        for (Object[] row : rows) {
            long[] slot = counts.computeIfAbsent((Long) row[0], k -> new long[3]);
            slot[((StudentAttendance.Status) row[1]).ordinal()] = (Long) row[2];
        }
        return counts;
    }

    private ReportRow row(long[] slot, String ref, String name, String detail) {
        long[] safe = slot != null ? slot : new long[3];
        return new ReportRow(ref, name, detail,
                safe[StudentAttendance.Status.PRESENT.ordinal()],
                safe[StudentAttendance.Status.ABSENT.ordinal()],
                safe[StudentAttendance.Status.LATE.ordinal()]);
    }
}
