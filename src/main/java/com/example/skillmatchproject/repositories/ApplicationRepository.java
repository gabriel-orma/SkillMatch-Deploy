package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.Application;
import com.example.skillmatchproject.entities.JobOffer;
import com.example.skillmatchproject.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByUserId(Long userId);
    List<Application> findByJobOfferId(Long jobOfferId);
    long countByJobOfferId(Long jobOfferId);
    boolean existsByUserIdAndJobOfferId(Long userId, Long jobOfferId);
    boolean existsByUserAndJobOffer(User user, JobOffer jobOffer);
}
