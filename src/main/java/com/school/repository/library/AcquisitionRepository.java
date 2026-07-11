package com.school.repository.library;

import com.school.domain.library.Acquisition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AcquisitionRepository extends JpaRepository<Acquisition, Long> {

    List<Acquisition> findAllByOrderByDateDesc();
}
