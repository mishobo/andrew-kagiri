package com.school.repository.payroll;

import com.school.domain.payroll.StatutorySettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PensionRepository extends JpaRepository<StatutorySettings.Pension, Long> {
    Optional<StatutorySettings.Pension> findFirstByOrderById();
}
