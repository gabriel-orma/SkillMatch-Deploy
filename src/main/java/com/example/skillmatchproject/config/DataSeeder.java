package com.example.skillmatchproject.config;

import com.example.skillmatchproject.entities.*;
import com.example.skillmatchproject.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Seeds the database with demo data when the application is started with the
 * "seed" profile active, e.g.:
 *
 * <pre>
 *   mvn spring-boot:run -Dspring-boot.run.profiles=seed
 *   # or
 *   java -jar target/skillmatchproject-0.0.1-SNAPSHOT.jar --spring.profiles.active=seed
 * </pre>
 *
 * The seeder is idempotent: it checks for the demo company email and exits
 * early if data is already present. It never runs by default, so production
 * runs are unaffected.
 *
 * <h3>Credentials created</h3>
 * <ul>
 *   <li><b>Company</b>: recruiter@acme.com / Acme12345!</li>
 *   <li><b>Company</b>: hr@globex.com   / Globex123!</li>
 *   <li><b>Student</b>: maria.garcia@uni.edu / Maria123!</li>
 *   <li><b>Student</b>: juan.perez@uni.edu  / Juan12345!</li>
 *   <li><b>Student</b>: ana.lopez@uni.edu   / Ana123456!</li>
 * </ul>
 */
@Slf4j
@Component
@Profile("seed")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobOfferRepository jobOfferRepository;
    private final ApplicationRepository applicationRepository;
    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;
    private final PasswordEncoder passwordEncoder;

    private static final String DEMO_COMPANY_EMAIL = "recruiter@acme.com";

    @Override
    public void run(String... args) {
        if (companyRepository.findByEmail(DEMO_COMPANY_EMAIL).isPresent()) {
            log.info("Seed data already present - skipping seeder.");
            return;
        }

        log.info("=== Seeding demo data ===");

        Company acme = createCompany("Acme Corp", DEMO_COMPANY_EMAIL, "Acme12345!",
                "A leading software company hiring junior backend engineers.");
        Company globex = createCompany("Globex Inc.", "hr@globex.com", "Globex123!",
                "Data analytics consultancy hiring across Latin America.");

        User maria = createUser("Maria", "Garcia", "maria.garcia@uni.edu", "Maria123!", "mariagarcia");
        User juan  = createUser("Juan",  "Perez",  "juan.perez@uni.edu",  "Juan12345!", "juanperez");
        User ana   = createUser("Ana",   "Lopez",  "ana.lopez@uni.edu",   "Ana123456!", "analopez");

        JobOffer backendOffer = createJobOffer(acme,
                "Junior Backend Engineer",
                "Build REST APIs with Spring Boot. Mentoring from senior engineers.",
                2500.00, "Java 17, Spring Boot, JPA, basic SQL.", 3,
                LocalDateTime.now().plusMonths(2));

        JobOffer dataOffer = createJobOffer(globex,
                "Junior Data Engineer",
                "Build ETL pipelines and dashboards.",
                2300.00, "Python, SQL, basic Spark.", 2,
                LocalDateTime.now().plusMonths(1));

        createApplication(maria, backendOffer);
        createApplication(juan,  backendOffer);
        createApplication(ana,   dataOffer);

        Assessment backendAssessment = createAssessment(acme, backendOffer,
                "Backend Java Assessment", "CODING", "PRIVATE");

        createQuestion(backendAssessment,
                "Implement a Java method that reverses a linked list in-place. " +
                "Provide the code and a brief explanation.");
        createQuestion(backendAssessment,
                "Explain the difference between FetchType.LAZY and FetchType.EAGER in JPA. " +
                "When would you use each?");
        createQuestion(backendAssessment,
                "Write a SQL query to get, for each company, the number of active job offers " +
                "with at least 1 vacancy left. Use JOINs and GROUP BY.");

        Assessment dataAssessment = createAssessment(globex, dataOffer,
                "Data Engineering Basics", "SQL", "PRIVATE");
        createQuestion(dataAssessment,
                "Given a table `orders(id, customer_id, total, created_at)`, write a SQL query " +
                "for the top 5 customers by total spend in the last 30 days.");

        log.info("=== Seed complete ===");
        log.info("Companies: {}", companyRepository.count());
        log.info("Users:     {}", userRepository.count());
        log.info("Offers:    {}", jobOfferRepository.count());
        log.info("Apps:      {}", applicationRepository.count());
        log.info("Assessments:{}", assessmentRepository.count());
        log.info("Questions: {}", questionRepository.count());
        log.info("------------------------------------------------------------");
        log.info("Try logging in as Company: recruiter@acme.com / Acme12345!");
        log.info("Try logging in as Student: maria.garcia@uni.edu / Maria123!");
        log.info("------------------------------------------------------------");
    }

    private Company createCompany(String name, String email, String rawPassword, String description) {
        Company c = Company.builder()
                .name(name)
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .description(description)
                .jobOffers(new java.util.ArrayList<>())
                .assessments(new java.util.ArrayList<>())
                .build();
        return companyRepository.save(c);
    }

    private User createUser(String first, String last, String email, String rawPassword, String github) {
        User u = User.builder()
                .firstName(first)
                .lastName(last)
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .githubUser(github)
                .applications(new java.util.ArrayList<>())
                .assessmentAttempts(new java.util.ArrayList<>())
                .build();
        return userRepository.save(u);
    }

    private JobOffer createJobOffer(Company company, String title, String description,
                                    Double salary, String requirements, Integer vacancies,
                                    LocalDateTime assessmentDate) {
        JobOffer offer = JobOffer.builder()
                .title(title)
                .description(description)
                .salary(salary)
                .requirements(requirements)
                .vacancies(vacancies)
                .assessmentDate(assessmentDate)
                .company(company)
                .applications(new java.util.ArrayList<>())
                .build();
        return jobOfferRepository.save(offer);
    }

    private void createApplication(User student, JobOffer offer) {
        Application app = Application.builder()
                .user(student)
                .jobOffer(offer)
                .applicationDate(LocalDate.now())
                .status("PENDING")
                .build();
        applicationRepository.save(app);
    }

    private Assessment createAssessment(Company company, JobOffer offer,
                                        String title, String type, String visibility) {
        Assessment a = Assessment.builder()
                .title(title)
                .type(type)
                .visibility(visibility)
                .company(company)
                .jobOffer(offer)
                .questions(new java.util.ArrayList<>())
                .build();
        return assessmentRepository.save(a);
    }

    private void createQuestion(Assessment assessment, String statement) {
        Question q = Question.builder()
                .statement(statement)
                .assessment(assessment)
                .build();
        questionRepository.save(q);
    }
}
