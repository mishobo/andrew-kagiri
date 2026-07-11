package com.school.repository.comms;

import com.school.domain.comms.SmsSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SmsSettingsRepository extends JpaRepository<SmsSettings, Long> {

    Optional<SmsSettings> findFirstByOrderById();

    Optional<SmsSettings> findBySchoolId(Long schoolId);
}
