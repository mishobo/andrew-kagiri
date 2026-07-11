package com.school.repository.timetable;

import com.school.domain.timetable.TimetableVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimetableVersionRepository extends JpaRepository<TimetableVersion, Long> {

    List<TimetableVersion> findAllByOrderByGeneratedAtDesc();
}
