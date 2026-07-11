package com.school.repository.payroll;

import com.school.domain.payroll.Payslip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    @Query("select p from Payslip p join fetch p.staff join fetch p.run " +
            "where p.run.id = :runId order by p.staff.name")
    List<Payslip> findByRun(@Param("runId") Long runId);

    @Query("select p from Payslip p join fetch p.staff join fetch p.run " +
            "where p.staff.id = :staffId and p.run.year = :year order by p.run.month")
    List<Payslip> findForStaffYear(@Param("staffId") Long staffId, @Param("year") int year);
}
