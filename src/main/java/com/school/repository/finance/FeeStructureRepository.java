package com.school.repository.finance;

import com.school.domain.finance.FeeStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {

    @Query("select f from FeeStructure f join fetch f.votehead join fetch f.schoolClass " +
            "join fetch f.term t join fetch t.academicYear where f.schoolClass.id = :classId and f.term.id = :termId")
    List<FeeStructure> findByClassAndTerm(@Param("classId") Long classId, @Param("termId") Long termId);

    Optional<FeeStructure> findBySchoolClassIdAndTermIdAndVoteheadId(Long classId, Long termId, Long voteheadId);

    @Query("select f.schoolClass.id, f.term.id, count(f), sum(f.amount) from FeeStructure f " +
            "group by f.schoolClass.id, f.term.id")
    List<Object[]> summarize();
}
