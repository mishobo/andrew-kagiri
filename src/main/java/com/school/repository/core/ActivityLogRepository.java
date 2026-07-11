package com.school.repository.core;

import com.school.domain.core.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);
}
