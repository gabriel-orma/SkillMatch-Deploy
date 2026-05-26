package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.Result;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ResultRepository extends JpaRepository<Result, Long> {
    Optional<Result> findByAnswerId(Long answerId);
}
