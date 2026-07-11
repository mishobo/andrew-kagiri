package com.school.repository.library;

import com.school.domain.library.BookIssue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface BookIssueRepository extends JpaRepository<BookIssue, Long> {

    @Query("select i from BookIssue i join fetch i.copy c join fetch c.book " +
            "join fetch i.student s join fetch s.schoolClass " +
            "where i.returnedDate is null order by i.dueDate")
    List<BookIssue> findOpen();

    long countByReturnedDateIsNull();

    long countByReturnedDateIsNullAndDueDateBefore(LocalDate date);

    long countByIssuedDate(LocalDate date);

    @Query("select coalesce(sum(i.fineAmount), 0) from BookIssue i where i.finePaid = false and i.fineAmount > 0")
    BigDecimal outstandingFines();

    @Query("select i from BookIssue i join fetch i.copy c join fetch c.book join fetch i.student " +
            "where i.fineAmount > 0 order by i.finePaid, i.id desc")
    List<BookIssue> findWithFines();

    @Query("select i from BookIssue i join fetch i.copy c join fetch c.book join fetch i.student " +
            "order by i.id desc limit 20")
    List<BookIssue> findRecent();

    @Query("select c.book.title, count(i) from BookIssue i join i.copy c group by c.book.title " +
            "order by count(i) desc limit 10")
    List<Object[]> mostBorrowed();

    @Query("select i from BookIssue i join fetch i.copy c join fetch c.book join fetch i.student " +
            "where i.issuedDate between :from and :to order by i.issuedDate desc")
    List<BookIssue> findByIssuedBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
