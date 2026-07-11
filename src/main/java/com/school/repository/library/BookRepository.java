package com.school.repository.library;

import com.school.domain.library.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    List<Book> findAllByOrderByTitle();

    @Query("select b.category, count(b) from Book b group by b.category")
    List<Object[]> countByCategory();
}
