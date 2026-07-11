package com.school.repository.payroll;

import com.school.domain.payroll.PayTypes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StaffDeductionRepository extends JpaRepository<PayTypes.StaffDeduction, Long> {
    @Query("select d from StaffDeduction d join fetch d.staff join fetch d.type order by d.staff.name")
    List<PayTypes.StaffDeduction> findAllWithDetails();

    List<PayTypes.StaffDeduction> findByStaffId(Long staffId);
}
