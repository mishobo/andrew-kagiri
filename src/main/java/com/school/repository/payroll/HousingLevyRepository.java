package com.school.repository.payroll;

import com.school.domain.payroll.StatutorySettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HousingLevyRepository extends JpaRepository<StatutorySettings.HousingLevy, Long> {
    Optional<StatutorySettings.HousingLevy> findFirstByOrderById();
}
