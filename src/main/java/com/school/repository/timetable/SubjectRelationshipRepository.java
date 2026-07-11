package com.school.repository.timetable;

import com.school.domain.timetable.SubjectRelationship;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubjectRelationshipRepository extends JpaRepository<SubjectRelationship, Long> {

    List<SubjectRelationship> findAllByOrderById();
}
