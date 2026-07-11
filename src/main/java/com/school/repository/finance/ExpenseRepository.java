package com.school.repository.finance;

import com.school.domain.finance.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findAllByOrderByDateDesc();

    @Query("select coalesce(sum(e.amount), 0) from Expense e where e.date between ?1 and ?2")
    BigDecimal totalBetween(LocalDate from, LocalDate to);

    @Query("select e.ledgerAccount.name, sum(e.amount) from Expense e " +
            "where e.date between ?1 and ?2 group by e.ledgerAccount.name order by sum(e.amount) desc")
    List<Object[]> byLedgerBetween(LocalDate from, LocalDate to);
}
