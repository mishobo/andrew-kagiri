package com.school.repository.finance;

import com.school.domain.finance.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    List<Supplier> findByActiveTrueOrderByName();

    List<Supplier> findAllByOrderByName();
}
