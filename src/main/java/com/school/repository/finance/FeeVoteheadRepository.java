package com.school.repository.finance;

import com.school.domain.finance.FeeVotehead;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeeVoteheadRepository extends JpaRepository<FeeVotehead, Long> {

    List<FeeVotehead> findAllByOrderByPriority();

    List<FeeVotehead> findByActiveTrueOrderByPriority();

    Optional<FeeVotehead> findByName(String name);
}
