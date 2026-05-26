package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.Application;
import com.example.skillmatchproject.entities.Company;
import com.example.skillmatchproject.entities.JobOffer;
import com.example.skillmatchproject.entities.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("ApplicationRepository Integration Tests")
class ApplicationRepositoryTest {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private TestEntityManager em;

    private User createValidUser(String email) {
        return User.builder().firstName("Ana").lastName("Gomez")
                .email(email).password("pass123").build();
    }

    private JobOffer createValidJobOffer() {
        Company company = Company.builder().name("Comp").email("c@comp.com").password("pwd").build();
        Company savedCompany = em.persist(company);

        return JobOffer.builder()
                .title("Dev").description("Desc").salary(2000.0).vacancies(2)
                .assessmentDate(LocalDateTime.now().plusDays(3)).company(savedCompany).build();
    }

    @Test
    @DisplayName("Should return true when user has applied to job offer")
    void shouldReturnTrueWhenUserHasAppliedToJobOffer() {
        User savedUser = em.persist(createValidUser("applicant@test.com"));
        JobOffer savedOffer = em.persist(createValidJobOffer());

        Application application = Application.builder()
                .applicationDate(LocalDate.now())
                .status("PENDING")
                .user(savedUser)
                .jobOffer(savedOffer)
                .build();
        em.persistAndFlush(application);

        boolean exists = applicationRepository.existsByUserIdAndJobOfferId(savedUser.getId(), savedOffer.getId());

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when user has not applied to job offer")
    void shouldReturnFalseWhenUserHasNotAppliedToJobOffer() {
        User savedUser = em.persist(createValidUser("noapply@test.com"));
        JobOffer savedOffer = em.persist(createValidJobOffer());
        em.flush();

        boolean exists = applicationRepository.existsByUserIdAndJobOfferId(savedUser.getId(), savedOffer.getId());

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should count applications by job offer ID when applications exist")
    void shouldCountApplicationsByJobOfferIdWhenApplicationsExist() {
        JobOffer savedOffer = em.persist(createValidJobOffer());
        User user1 = em.persist(createValidUser("user1@test.com"));
        User user2 = em.persist(createValidUser("user2@test.com"));

        Application app1 = Application.builder()
                .applicationDate(LocalDate.now()).status("PENDING")
                .user(user1).jobOffer(savedOffer).build();
        em.persist(app1);

        Application app2 = Application.builder()
                .applicationDate(LocalDate.now()).status("PENDING")
                .user(user2).jobOffer(savedOffer).build();
        em.persistAndFlush(app2);

        long count = applicationRepository.countByJobOfferId(savedOffer.getId());

        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should find applications by job offer ID")
    void shouldFindApplicationsByJobOfferId() {
        JobOffer savedOffer = em.persist(createValidJobOffer());
        User user = em.persist(createValidUser("finder@test.com"));

        Application app = Application.builder()
                .applicationDate(LocalDate.now()).status("PENDING")
                .user(user).jobOffer(savedOffer).build();
        em.persistAndFlush(app);

        List<Application> results = applicationRepository.findByJobOfferId(savedOffer.getId());

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getStatus()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Should find applications by user ID")
    void shouldFindApplicationsByUserId() {
        JobOffer savedOffer = em.persist(createValidJobOffer());
        User user = em.persist(createValidUser("userfinder@test.com"));

        Application app = Application.builder()
                .applicationDate(LocalDate.now()).status("PENDING")
                .user(user).jobOffer(savedOffer).build();
        em.persistAndFlush(app);

        List<Application> results = applicationRepository.findByUserId(user.getId());

        assertThat(results).hasSize(1);
    }
}
