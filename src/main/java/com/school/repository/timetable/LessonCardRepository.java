package com.school.repository.timetable;

import com.school.domain.timetable.LessonCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LessonCardRepository extends JpaRepository<LessonCard, Long> {

    @Query("select c from LessonCard c join fetch c.teacher join fetch c.subject " +
            "join fetch c.schoolClass left join fetch c.stream where c.term.id = :termId")
    List<LessonCard> findByTerm(@Param("termId") Long termId);

    long countByTermId(Long termId);
}
