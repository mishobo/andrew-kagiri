package com.school.repository.student;

import com.school.domain.student.StudentAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface StudentAttendanceRepository extends JpaRepository<StudentAttendance, Long> {

    List<StudentAttendance> findByDateAndStudentIdIn(LocalDate date, List<Long> studentIds);

    @Query("select a.student.id, a.status, count(a) from StudentAttendance a " +
            "where a.student.schoolClass.id = :classId and a.date between :from and :to " +
            "group by a.student.id, a.status")
    List<Object[]> summarize(@Param("classId") Long classId,
                             @Param("from") LocalDate from,
                             @Param("to") LocalDate to);
}
