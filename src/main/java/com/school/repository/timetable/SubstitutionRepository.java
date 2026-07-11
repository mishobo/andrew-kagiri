package com.school.repository.timetable;

import com.school.domain.timetable.Substitution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SubstitutionRepository extends JpaRepository<Substitution, Long> {

    List<Substitution> findByDateOrderById(LocalDate date);

    List<Substitution> findTop50ByOrderByDateDesc();
}
