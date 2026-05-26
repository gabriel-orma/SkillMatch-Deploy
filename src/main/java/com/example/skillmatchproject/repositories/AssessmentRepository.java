package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssessmentRepository extends JpaRepository<Assessment, Long> {
    List<Assessment> findByCompanyId(Long companyId);
    Optional<Assessment> findByJobOfferId(Long jobOfferId);
}
