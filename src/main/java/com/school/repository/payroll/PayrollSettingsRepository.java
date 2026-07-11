package com.school.repository.payroll;

import com.school.domain.payroll.PayrollSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PayrollSettingsRepository extends JpaRepository<PayrollSettings, Long> {
    Optional<PayrollSettings> findFirstByOrderById();
}
