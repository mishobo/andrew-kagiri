package com.school.repository.finance;

import com.school.domain.finance.PromissoryNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PromissoryNoteRepository extends JpaRepository<PromissoryNote, Long> {

    List<PromissoryNote> findAllByOrderByPromisedDate();
}
