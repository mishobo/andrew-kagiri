package com.school.repository.finance;

import com.school.domain.finance.FinanceSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FinanceSettingsRepository extends JpaRepository<FinanceSettings, Long> {

    Optional<FinanceSettings> findFirstByOrderById();
}
