package com.school.repository.comms;

import com.school.domain.comms.SmsLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SmsLogRepository extends JpaRepository<SmsLog, Long> {

    List<SmsLog> findTop100ByOrderByCreatedAtDesc();
}
