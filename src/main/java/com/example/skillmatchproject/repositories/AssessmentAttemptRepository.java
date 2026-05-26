package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.Assessment;
import com.example.skillmatchproject.entities.AssessmentAttempt;
import com.example.skillmatchproject.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssessmentAttemptRepository extends JpaRepository<AssessmentAttempt, Long> {

    List<AssessmentAttempt> findByUserId(Long userId);

    Optional<AssessmentAttempt> findByUserIdAndAssessmentId(Long userId, Long assessmentId);

    boolean existsByUserAndAssessment(User user, Assessment assessment);

    @Query("SELECT a FROM AssessmentAttempt a WHERE a.assessment.jobOffer.id = :jobOfferId ORDER BY a.totalScore DESC")
    List<AssessmentAttempt> findByJobOfferIdOrderByTotalScoreDesc(@Param("jobOfferId") Long jobOfferId);

    Optional<AssessmentAttempt> findByAssessmentIdAndUser_Email(Long assessmentId, String userEmail);

    List<AssessmentAttempt> findByAssessmentIdOrderByTotalScoreDesc(Long assessmentId);
}
