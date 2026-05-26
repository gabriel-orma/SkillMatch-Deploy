package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.Company;
import com.example.skillmatchproject.entities.JobOffer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("JobOfferRepository Integration Tests")
class JobOfferRepositoryTest {

    @Autowired
    private JobOfferRepository jobOfferRepository;

    @Autowired
    private TestEntityManager em;

    @Test
    @DisplayName("Should find job offers by company ID when offers exist")
    void shouldFindJobOffersByCompanyIdWhenOffersExist() {
        Company company = Company.builder()
                .name("Tech Corp")
                .email("tech@company.com")
                .password("pass123")
                .build();
        Company savedCompany = em.persistAndFlush(company);

        JobOffer offer1 = JobOffer.builder()
                .title("Backend Developer")
                .description("Java Developer needed")
                .salary(5000.0)
                .vacancies(2)
                .assessmentDate(LocalDateTime.now().plusDays(5))
                .company(savedCompany)
                .build();
        em.persist(offer1);

        JobOffer offer2 = JobOffer.builder()
                .title("Frontend Developer")
                .description("React Developer needed")
                .salary(4000.0)
                .vacancies(1)
                .assessmentDate(LocalDateTime.now().plusDays(7))
                .company(savedCompany)
                .build();
        em.persistAndFlush(offer2);

        List<JobOffer> offers = jobOfferRepository.findByCompanyId(savedCompany.getId());

        assertThat(offers).hasSize(2);
    }

    @Test
    @DisplayName("Should return empty list when company has no job offers")
    void shouldReturnEmptyListWhenCompanyHasNoJobOffers() {
        Company company = Company.builder()
                .name("Empty Corp")
                .email("empty@company.com")
                .password("pass123")
                .build();
        Company savedCompany = em.persistAndFlush(company);

        List<JobOffer> offers = jobOfferRepository.findByCompanyId(savedCompany.getId());

        assertThat(offers).isEmpty();
    }

    @Test
    @DisplayName("Should persist job offer with all required fields")
    void shouldPersistJobOfferWithAllRequiredFields() {
        Company company = Company.builder()
                .name("Full Corp")
                .email("full@company.com")
                .password("pass123")
                .build();
        Company savedCompany = em.persistAndFlush(company);

        JobOffer offer = JobOffer.builder()
                .title("Data Engineer")
                .description("ETL pipelines")
                .salary(3500.0)
                .requirements("Python, SQL")
                .vacancies(1)
                .assessmentDate(LocalDateTime.now().plusDays(10))
                .company(savedCompany)
                .build();

        JobOffer saved = jobOfferRepository.save(offer);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getTitle()).isEqualTo("Data Engineer");
        assertThat(saved.getCompany().getId()).isEqualTo(savedCompany.getId());
    }
}
