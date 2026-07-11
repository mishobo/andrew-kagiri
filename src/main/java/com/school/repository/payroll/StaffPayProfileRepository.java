package com.school.repository.payroll;

import com.school.domain.payroll.StaffPayProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StaffPayProfileRepository extends JpaRepository<StaffPayProfile, Long> {
    Optional<StaffPayProfile> findByStaffId(Long staffId);

    @Query("select p from StaffPayProfile p join fetch p.staff order by p.staff.name")
    List<StaffPayProfile> findAllWithStaff();
}
