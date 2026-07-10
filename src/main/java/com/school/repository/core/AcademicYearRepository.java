package com.school.repository.core;

import com.school.domain.core.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {

    Optional<AcademicYear> findFirstByCurrentTrue();

    List<AcademicYear> findAllByOrderByYearDesc();
}
