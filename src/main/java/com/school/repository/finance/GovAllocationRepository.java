package com.school.repository.finance;

import com.school.domain.finance.GovAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface GovAllocationRepository extends JpaRepository<GovAllocation, Long> {

    List<GovAllocation> findAllByOrderByDateDesc();

    @Query("select coalesce(sum(g.amount), 0) from GovAllocation g where g.date between ?1 and ?2")
    BigDecimal totalBetween(LocalDate from, LocalDate to);
}
