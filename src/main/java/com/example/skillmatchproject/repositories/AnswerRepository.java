package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.Answer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AnswerRepository extends JpaRepository<Answer, Long> {
    List<Answer> findByAssessmentAttemptId(Long attemptId);
}
