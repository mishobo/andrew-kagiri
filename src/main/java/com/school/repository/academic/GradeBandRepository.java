package com.school.repository.academic;

import com.school.domain.academic.GradeBand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GradeBandRepository extends JpaRepository<GradeBand, Long> {

    List<GradeBand> findAllByOrderByMinScoreDesc();
}
