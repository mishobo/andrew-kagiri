package com.school.repository.payroll;

import com.school.domain.payroll.PayTypes;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllowanceTypeRepository extends JpaRepository<PayTypes.AllowanceType, Long> {
    List<PayTypes.AllowanceType> findAllByOrderByName();
}
