package com.school.repository.academic;

import com.school.domain.academic.Mark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MarkRepository extends JpaRepository<Mark, Long> {

    @Query("select m from Mark m where m.exam.id = :examId and m.subject.id = :subjectId " +
            "and m.student.schoolClass.id = :classId")
    List<Mark> findForClass(@Param("examId") Long examId,
                            @Param("subjectId") Long subjectId,
                            @Param("classId") Long classId);

    @Query("select m from Mark m join fetch m.student join fetch m.subject " +
            "where m.exam.id = :examId and m.student.schoolClass.id = :classId")
    List<Mark> findForExamAndClass(@Param("examId") Long examId, @Param("classId") Long classId);

    @Query("select m.subject.id, count(m) from Mark m where m.exam.id = :examId " +
            "and m.student.schoolClass.id = :classId group by m.subject.id")
    List<Object[]> countBySubjectForExamAndClass(@Param("examId") Long examId,
                                                 @Param("classId") Long classId);
}
