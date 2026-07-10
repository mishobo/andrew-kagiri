package com.school.repository.staff;

import com.school.domain.staff.Staff;
import com.school.domain.student.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StaffRepository extends JpaRepository<Staff, Long>, JpaSpecificationExecutor<Staff> {

    long countByStatus(Staff.Status status);

    long countByStatusAndGender(Staff.Status status, Student.Gender gender);

    long countByStatusAndEmploymentType(Staff.Status status, Staff.EmploymentType employmentType);

    @Query("select s.staffRole, count(s) from Staff s where s.status = :status " +
            "group by s.staffRole order by count(s) desc")
    List<Object[]> countByRole(@Param("status") Staff.Status status);

    List<Staff> findByStatusOrderByName(Staff.Status status);
}
