package com.school.repository.library;

import com.school.domain.library.Stocktake;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StocktakeRepository extends JpaRepository<Stocktake, Long> {

    List<Stocktake> findAllByOrderByTakenOnDesc();
}
