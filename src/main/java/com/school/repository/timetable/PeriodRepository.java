package com.school.repository.timetable;

import com.school.domain.timetable.Period;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PeriodRepository extends JpaRepository<Period, Long> {

    List<Period> findAllByOrderByPosition();

    List<Period> findByTypeOrderByPosition(Period.Type type);
}
