package com.school.repository.academic;

import com.school.domain.academic.Exam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findAllByOrderByCreatedAtDesc();

    List<Exam> findByTermIdOrderByName(Long termId);
}
