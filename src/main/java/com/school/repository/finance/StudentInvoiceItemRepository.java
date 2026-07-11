package com.school.repository.finance;

import com.school.domain.finance.StudentInvoiceItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface StudentInvoiceItemRepository extends JpaRepository<StudentInvoiceItem, Long> {

    @Query("select i from StudentInvoiceItem i join fetch i.votehead " +
            "where i.student.id = :studentId and i.term.id = :termId order by i.votehead.priority")
    List<StudentInvoiceItem> findForStudentTerm(@Param("studentId") Long studentId, @Param("termId") Long termId);

    @Query("select coalesce(sum(i.amount), 0) from StudentInvoiceItem i " +
            "where i.student.id = :studentId and i.term.id = :termId")
    BigDecimal invoicedTotal(@Param("studentId") Long studentId, @Param("termId") Long termId);

    @Query("select i.student.id, sum(i.amount) from StudentInvoiceItem i " +
            "where i.term.id = :termId group by i.student.id")
    List<Object[]> invoicedByStudent(@Param("termId") Long termId);

    @Query("select i.votehead.name, sum(i.amount) from StudentInvoiceItem i " +
            "where i.term.id = :termId group by i.votehead.name, i.votehead.priority order by i.votehead.priority")
    List<Object[]> invoicedByVotehead(@Param("termId") Long termId);

    boolean existsByStudentIdAndTermIdAndVoteheadId(Long studentId, Long termId, Long voteheadId);
}
