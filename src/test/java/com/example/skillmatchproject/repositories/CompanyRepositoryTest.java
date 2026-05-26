package com.example.skillmatchproject.repositories;

import com.example.skillmatchproject.entities.Company;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("CompanyRepository Integration Tests")
class CompanyRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private TestEntityManager em;

    private Company createValidCompany(String email) {
        return Company.builder()
                .name("Tech Corp")
                .email(email)
                .password("secret123")
                .build();
    }

    @Test
    @DisplayName("Should find company by email when company exists")
    void shouldFindCompanyByEmailWhenCompanyExists() {
        Company company = createValidCompany("hr@company.com");
        em.persistAndFlush(company);

        Optional<Company> found = companyRepository.findByEmail("hr@company.com");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("hr@company.com");
    }

    @Test
    @DisplayName("Should return empty when company email does not exist")
    void shouldReturnEmptyWhenCompanyEmailDoesNotExist() {
        Optional<Company> found = companyRepository.findByEmail("nobody@company.com");

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should return true when company email exists")
    void shouldReturnTrueWhenCompanyEmailExists() {
        em.persistAndFlush(createValidCompany("exists@company.com"));

        boolean exists = companyRepository.existsByEmail("exists@company.com");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when company email does not exist")
    void shouldReturnFalseWhenCompanyEmailDoesNotExist() {
        boolean exists = companyRepository.existsByEmail("nope@company.com");

        assertThat(exists).isFalse();
    }
}
