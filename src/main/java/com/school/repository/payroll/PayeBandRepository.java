package com.school.repository.payroll;

import com.school.domain.payroll.PayeBand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PayeBandRepository extends JpaRepository<PayeBand, Long> {
    List<PayeBand> findAllByOrderByMinAmount();
}
