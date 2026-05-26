package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("AssessmentAttemptRepository Integration Tests")
class AssessmentAttemptRepositoryTest {

    @Autowired
    private AssessmentAttemptRepository attemptRepository;

    @Autowired
    private TestEntityManager em;

    private User createValidUser(String email) {
        return User.builder().firstName("Luis").lastName("Perez")
                .email(email).password("pass123").build();
    }

    private Assessment createValidAssessment() {
        Company company = Company.builder().name("EvalCorp").email("eval@corp.com").password("pwd").build();
        Company savedCompany = em.persist(company);

        JobOffer offer = JobOffer.builder()
                .title("Dev").description("Desc").salary(2000.0).vacancies(1)
                .assessmentDate(LocalDateTime.now().plusDays(3)).company(savedCompany).build();
        JobOffer savedOffer = em.persist(offer);

        Assessment assessment = Assessment.builder()
                .title("Java Assessment")
                .type("CODING")
                .visibility("PUBLIC")
                .company(savedCompany)
                .jobOffer(savedOffer)
                .build();
        return em.persist(assessment);
    }

    @Test
    @DisplayName("Should find attempts by job offer ID ordered by total score descending")
    void shouldFindAttemptsByJobOfferIdOrderedByTotalScoreDescending() {
        Assessment savedAssessment = createValidAssessment();
        Long jobOfferId = savedAssessment.getJobOffer().getId();

        User user1 = em.persist(createValidUser("u1@test.com"));
        User user2 = em.persist(createValidUser("u2@test.com"));

        AssessmentAttempt attempt1 = new AssessmentAttempt();
        attempt1.setUser(user1);
        attempt1.setAssessment(savedAssessment);
        attempt1.setAttemptDate(LocalDate.now());
        attempt1.setStatus("COMPLETED");
        attempt1.setTotalScore(50.0);
        em.persist(attempt1);

        AssessmentAttempt attempt2 = new AssessmentAttempt();
        attempt2.setUser(user2);
        attempt2.setAssessment(savedAssessment);
        attempt2.setAttemptDate(LocalDate.now());
        attempt2.setStatus("COMPLETED");
        attempt2.setTotalScore(95.5);
        em.persistAndFlush(attempt2);

        List<AssessmentAttempt> results = attemptRepository.findByJobOfferIdOrderByTotalScoreDesc(jobOfferId);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getTotalScore()).isEqualTo(95.5);
        assertThat(results.get(1).getTotalScore()).isEqualTo(50.0);
    }

    @Test
    @DisplayName("Should find attempt by assessment ID and user email when exists")
    void shouldFindAttemptByAssessmentIdAndUserEmailWhenExists() {
        User savedUser = em.persist(createValidUser("candidate@test.com"));
        Assessment savedAssessment = createValidAssessment();

        AssessmentAttempt attempt = new AssessmentAttempt();
        attempt.setUser(savedUser);
        attempt.setAssessment(savedAssessment);
        attempt.setAttemptDate(LocalDate.now());
        attempt.setStatus("COMPLETED");
        em.persistAndFlush(attempt);

        Optional<AssessmentAttempt> found = attemptRepository
                .findByAssessmentIdAndUser_Email(savedAssessment.getId(), "candidate@test.com");

        assertThat(found).isPresent();
        assertThat(found.get().getUser().getEmail()).isEqualTo("candidate@test.com");
    }

    @Test
    @DisplayName("Should return true when user has attempted assessment")
    void shouldReturnTrueWhenUserHasAttemptedAssessment() {
        User savedUser = em.persist(createValidUser("attempter@test.com"));
        Assessment savedAssessment = createValidAssessment();

        AssessmentAttempt attempt = new AssessmentAttempt();
        attempt.setUser(savedUser);
        attempt.setAssessment(savedAssessment);
        attempt.setAttemptDate(LocalDate.now());
        attempt.setStatus("PENDING_AI_EVALUATION");
        em.persistAndFlush(attempt);

        boolean exists = attemptRepository.existsByUserAndAssessment(savedUser, savedAssessment);

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should find attempts by assessment ID ordered by total score descending")
    void shouldFindAttemptsByAssessmentIdOrderedByTotalScoreDescending() {
        Assessment savedAssessment = createValidAssessment();
        User u1 = em.persist(createValidUser("ord1@test.com"));
        User u2 = em.persist(createValidUser("ord2@test.com"));

        AssessmentAttempt a1 = new AssessmentAttempt();
        a1.setUser(u1);
        a1.setAssessment(savedAssessment);
        a1.setAttemptDate(LocalDate.now());
        a1.setStatus("COMPLETED");
        a1.setTotalScore(10.0);
        em.persist(a1);

        AssessmentAttempt a2 = new AssessmentAttempt();
        a2.setUser(u2);
        a2.setAssessment(savedAssessment);
        a2.setAttemptDate(LocalDate.now());
        a2.setStatus("COMPLETED");
        a2.setTotalScore(20.0);
        em.persistAndFlush(a2);

        List<AssessmentAttempt> results = attemptRepository
                .findByAssessmentIdOrderByTotalScoreDesc(savedAssessment.getId());

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getTotalScore()).isEqualTo(20.0);
    }
}
