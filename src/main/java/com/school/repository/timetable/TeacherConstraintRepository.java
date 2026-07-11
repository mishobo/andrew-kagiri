package com.school.repository.timetable;

import com.school.domain.timetable.TeacherConstraint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeacherConstraintRepository extends JpaRepository<TeacherConstraint, Long> {

    List<TeacherConstraint> findByTeacherId(Long teacherId);

    List<TeacherConstraint> findAllByOrderByTeacherId();
}
