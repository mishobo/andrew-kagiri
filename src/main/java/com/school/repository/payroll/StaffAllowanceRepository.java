package com.school.repository.payroll;

import com.school.domain.payroll.PayTypes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StaffAllowanceRepository extends JpaRepository<PayTypes.StaffAllowance, Long> {
    @Query("select a from StaffAllowance a join fetch a.staff join fetch a.type order by a.staff.name")
    List<PayTypes.StaffAllowance> findAllWithDetails();

    List<PayTypes.StaffAllowance> findByStaffId(Long staffId);
}
