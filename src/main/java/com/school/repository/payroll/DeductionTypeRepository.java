package com.school.repository.payroll;

import com.school.domain.payroll.PayTypes;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeductionTypeRepository extends JpaRepository<PayTypes.DeductionType, Long> {
    List<PayTypes.DeductionType> findAllByOrderByName();
}
