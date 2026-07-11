package com.school.repository.timetable;

import com.school.domain.timetable.TimetableSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TimetableSlotRepository extends JpaRepository<TimetableSlot, Long> {

    @Query("select s from TimetableSlot s " +
            "join fetch s.lessonCard c join fetch c.teacher join fetch c.subject " +
            "join fetch c.schoolClass left join fetch c.stream join fetch s.period " +
            "left join fetch s.room where s.version.id = :versionId")
    List<TimetableSlot> findByVersion(@Param("versionId") Long versionId);

    long countByVersionId(Long versionId);

    void deleteByVersionId(Long versionId);
}
