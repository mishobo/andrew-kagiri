package com.school.repository.payroll;

import com.school.domain.payroll.StatutorySettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NssfRepository extends JpaRepository<StatutorySettings.Nssf, Long> {
    Optional<StatutorySettings.Nssf> findFirstByOrderById();
}
