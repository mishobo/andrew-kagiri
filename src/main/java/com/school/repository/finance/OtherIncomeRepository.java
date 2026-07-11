package com.school.repository.finance;

import com.school.domain.finance.OtherIncome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface OtherIncomeRepository extends JpaRepository<OtherIncome, Long> {

    List<OtherIncome> findAllByOrderByDateDesc();

    @Query("select coalesce(sum(i.amount), 0) from OtherIncome i where i.date between ?1 and ?2")
    BigDecimal totalBetween(LocalDate from, LocalDate to);
}
