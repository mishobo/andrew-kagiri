package com.school.repository.finance;

import com.school.domain.finance.InvoiceRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InvoiceRunRepository extends JpaRepository<InvoiceRun, Long> {

    Optional<InvoiceRun> findBySchoolClassIdAndTermId(Long classId, Long termId);
}
