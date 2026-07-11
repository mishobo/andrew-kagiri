package com.school.repository.finance;

import com.school.domain.finance.FeePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface FeePaymentRepository extends JpaRepository<FeePayment, Long> {

    @Query("select p from FeePayment p join fetch p.student s join fetch s.schoolClass " +
            "where p.date between :from and :to order by p.date desc, p.id desc")
    List<FeePayment> findBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select coalesce(sum(p.amount), 0) from FeePayment p " +
            "where p.student.id = :studentId and p.term.id = :termId")
    BigDecimal paidTotal(@Param("studentId") Long studentId, @Param("termId") Long termId);

    @Query("select p.student.id, sum(p.amount) from FeePayment p " +
            "where p.term.id = :termId group by p.student.id")
    List<Object[]> paidByStudent(@Param("termId") Long termId);

    @Query("select p.student.id, sum(p.amount) from FeePayment p " +
            "where p.term.id = :termId and p.date <= :asAt group by p.student.id")
    List<Object[]> paidByStudentAsAt(@Param("termId") Long termId, @Param("asAt") LocalDate asAt);

    @Query("select p from FeePayment p join fetch p.student where p.student.id = :studentId " +
            "and p.term.id = :termId order by p.date")
    List<FeePayment> findForStudentTerm(@Param("studentId") Long studentId, @Param("termId") Long termId);

    @Query("select coalesce(sum(p.amount), 0) from FeePayment p where p.date between :from and :to")
    BigDecimal totalBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
