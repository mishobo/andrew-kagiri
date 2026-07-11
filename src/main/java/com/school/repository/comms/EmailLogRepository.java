package com.school.repository.comms;

import com.school.domain.comms.EmailLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    List<EmailLog> findTop100ByOrderByCreatedAtDesc();
}
