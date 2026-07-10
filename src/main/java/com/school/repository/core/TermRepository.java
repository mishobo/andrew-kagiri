package com.school.repository.core;

import com.school.domain.core.Term;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TermRepository extends JpaRepository<Term, Long> {

    Optional<Term> findFirstByCurrentTrue();

    List<Term> findByAcademicYearIdOrderByTermNumber(Long academicYearId);
}
