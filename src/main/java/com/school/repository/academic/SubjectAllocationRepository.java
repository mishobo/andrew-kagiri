package com.school.repository.academic;

import com.school.domain.academic.SubjectAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SubjectAllocationRepository extends JpaRepository<SubjectAllocation, Long> {

    @Query("select a from SubjectAllocation a where a.subject.id = :subjectId and a.term.id = :termId " +
            "and a.student.schoolClass.id = :classId")
    List<SubjectAllocation> findForClass(@Param("subjectId") Long subjectId,
                                         @Param("termId") Long termId,
                                         @Param("classId") Long classId);

    long countBySubjectIdAndTermId(Long subjectId, Long termId);
}
