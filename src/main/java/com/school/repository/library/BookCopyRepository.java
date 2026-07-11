package com.school.repository.library;

import com.school.domain.library.BookCopy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {

    long count();

    long countByStatus(BookCopy.Status status);

    long countByBookId(Long bookId);

    long countByBookIdAndStatus(Long bookId, BookCopy.Status status);

    Optional<BookCopy> findFirstByBookIdAndStatusOrderByCopyNumber(Long bookId, BookCopy.Status status);

    List<BookCopy> findByBookIdOrderByCopyNumber(Long bookId);
}
