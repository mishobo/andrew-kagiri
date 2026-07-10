package com.school.repository.core;

import com.school.domain.core.Stream;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StreamRepository extends JpaRepository<Stream, Long> {

    List<Stream> findBySchoolClassIdOrderByName(Long classId);
}
