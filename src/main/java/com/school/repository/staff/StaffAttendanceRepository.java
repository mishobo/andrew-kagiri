package com.school.repository.staff;

import com.school.domain.staff.StaffAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface StaffAttendanceRepository extends JpaRepository<StaffAttendance, Long> {

    List<StaffAttendance> findByDate(LocalDate date);

    @Query("select a.staff.id, a.status, count(a) from StaffAttendance a " +
            "where a.date between :from and :to group by a.staff.id, a.status")
    List<Object[]> summarize(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
