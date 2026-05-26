# SkillMatch — Backend

A Spring Boot REST API that connects companies with candidates through 
assessments evaluated by Gemini. Companies publish job offers and
custom assessments; students apply, attempt the assessments, and receive an
AI-generated score and feedback. The company contact
top candidates by email.

---

## Table of contents

1. [Tech stack](#tech-stack)
2. [How to run it](#how-to-run-it)
3. [Project layout](#project-layout)
4. [Domain model — entities & relations](#domain-model--entities--relations)
5. [The two roles: USER and COMPANY](#the-two-roles-user-and-company)
6. [Authentication flow (JWT)](#authentication-flow-jwt)
7. [Lifecycle of an assessment attempt (the event flow)](#lifecycle-of-an-assessment-attempt-the-event-flow)
8. [DTOs](#dtos)
9. [Exceptions and HTTP status codes](#exceptions-and-http-status-codes)
10. [Endpoints reference](#endpoints-reference)
11. [Notes on design decisions](#notes-on-design-decisions)
12. [Fixes vs the original code](#fixes-vs-the-original-code)

---

## Tech stack

- **Java 17**, **Spring Boot 3.3**
- **Spring Web**, **Spring Data JPA**, **Spring Security**, **Spring Mail**
- **JJWT 0.11** for JWT issuing/parsing
- **ModelMapper** for DTO ↔ entity conversion
- **Lombok** for boilerplate-free entities/DTOs
- **PostgreSQL** as the default database (H2 also wired in for quick local tests)
- **Google Gemini** (REST) for AI evaluation

---

## How to run it

### 1. Database

Default config expects PostgreSQL on `localhost:5432` with database `skillmatch`:

```sql
CREATE DATABASE skillmatch;
```

Or switch to H2 for a one-shot run by changing `application.properties`:

```properties
spring.datasource.url=jdbc:h2:mem:skillmatch
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect
```

### 2. Configure secrets

This project uses a .env file to keep sensitive credentials secure.
Create a file named .env in the root directory of the project (at the same level as your pom.xml) and add the following variables:


# .env
DB_URL=jdbc:postgresql://localhost:5432/skillmatch
DB_USERNAME=postgres
DB_PASSWORD=your_db_password


JWT_SECRET=your_jwt_secret_key_here

GEMINI_API_URL=[https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent?key=YOUR_API_KEY](https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent?key=YOUR_API_KEY)

MAIL_USERNAME=your_email@domain.com
MAIL_PASSWORD=your_app_password

### 3. Build & run



```bash
./mvnw clean spring-boot:run
# or
mvn clean spring-boot:run
```

API is then served at `http://localhost:8080`.

---

## Project layout

```
src/main/java/com/example/skillmatchproject
├── SkillMatchProject.java          
├── config/
│   ├── AppConfig.java             
│   └── ModelMapperConfig.java      
├── controllers/                    
│   ├── AuthController.java
│   ├── ApplicationController.java
│   ├── AssessmentController.java
│   ├── AttemptController.java
│   ├── CompanyNotificationController.java
│   └── JobOfferController.java
├── dtos/                           # Request/response
├── entities/                       
├── events/
│   └── AttemptSubmittedEvent.java  # Triggers async AI evaluation
├── exceptions/                     # exceptions + GlobalExceptionHandler
├── repositories/                   # Spring Data JPA interfaces
├── security/
│   ├── JwtService.java             
│   ├── JwtAuthenticationFilter.java
│   └── SecurityConfig.java         
└── services/                       
    ├── AuthService.java
    ├── ApplicationService.java
    ├── AssessmentService.java
    ├── AttemptService.java
    ├── JobOfferService.java
    ├── AiEvaluationService.java    # @AsyncEvent listener for AttemptSubmittedEvent
    └── EmailService.java
```

---

## Domain model — entities & relations

```
   Company 1───────* JobOffer 1───────* Application *───────1 User
      │                  │                                       │
      │ 1                │ 1                                     │
      │                  │                                       │
      *                  1                                       *
   Assessment ─────────1 (each Assessment belongs to one         │
      │                   JobOffer; visibility = PUBLIC/PRIVATE) │
      │ 1                                                        │
      *                                                          *                              
   Question                                              AssessmentAttempt
                                                                 │ 1
                                                                 *
                                                              Answer
                                                                 │ 1
                                                                 1

```

### Entities, one by one

- **`User`** — student. Has `firstName`, `lastName`, `email` (unique),
  `password` (BCrypt-hashed), optional `githubUser`, optional `generalScore`.
  Owns `applications` and `assessmentAttempts`.

- **`Company`** — employer. Has `name`, `description`, `email` (unique),
  `password` (BCrypt). Owns `jobOffers` and `assessments`.

- **`JobOffer`** — a vacancy. Has `title`, `description`, `salary`,
  `requirements`, `vacancies` (cap), `assessmentDate` (must be in the future),
  belongs to one `Company`, and has many `applications`.

- **`Application`** — link entity between `User` and `JobOffer`. Has
  `applicationDate` and `status` (`PENDING` / `ACCEPTED` / `REJECTED`).
  A student can apply at most once per offer and only while vacancies remain.

- **`Assessment`** — a test attached to a `JobOffer`. Has `title`, `type`
  (`CODING` / `SQL` / `LOGIC`), `visibility` (`PUBLIC` / `PRIVATE`), and a list
  of `Question`s. Owned by a `Company`.

- **`Question`** — single open-ended prompt within an `Assessment`.

- **`AssessmentAttempt`** — a student's submission for one `Assessment`. Holds
  `attemptDate`, `status` (`PENDING_AI_EVALUATION` → `COMPLETED` /
  `AI_EVALUATION_FAILED`), and the AI-produced `totalScore` + `globalFeedback`.
  Cascades to its `Answer`s.

- **`Answer`** — the student's text/code for a single `Question` inside an
  `AssessmentAttempt`.


### Relations

| Relation                                     | Type                                                                                  |
|----------------------------------------------|---------------------------------------------------------------------------------------|
| Company → JobOffer                           | 1 : N                                                                                 |
| Company → Assessment                         | 1 : N                                                                                 |
| JobOffer → Application                       | 1 : N                                                                                 |
| User → Application                           | 1 : N                                                                                 |
| JobOffer → Assessment                        | 1 : 1 (every Assessment belongs to one Offer; one Offer typically has one Assessment) |
| Assessment → Question                        | 1 : N                                                                                 |
| User → AssessmentAttempt                     | 1 : N                                                                                 |
| Assessment → AssessmentAttempt               | 1 : N                                                                                 |
| AssessmentAttempt → Answer                   | 1 : N (cascade)                                                                       |


---

## USER and COMPANY

Each of them has its own role so controllers can differntiate them, also for that to work
a user can have the same email as a company, since they use the same logic for /login authentication.

Method-level access control is done with `@PreAuthorize("hasRole('USER')")`
or `@PreAuthorize("hasRole('COMPANY')")` on controller methods. Ownership
checks (e.g. *is this company the owner of this job offer?*) live inside the
services and throw `ForbiddenOperationException` → HTTP 403.

---

## Authentication flow (JWT)

1. **Register** at `/api/v1/auth/register/user` or `/register/company`.
   The service hashes the password (BCrypt), saves the entity, generates a JWT
   with claims `{ sub: email, id, role }`, and returns it.
2. **Login** at `/api/v1/auth/login` with `email`, `password`, and
   `accountType` (`"USER"` or `"COMPANY"`). On success: same token shape.
3. The client sends `Authorization: Bearer <token>` on every protected call.
4. `JwtAuthenticationFilter` extracts the email, looks the principal up in the
   appropriate repository (User or Company based on the role claim), and
   populates Spring Security's `SecurityContextHolder`. From that point on,
   `Authentication#getName()` returns the principal's email.

Token lifetime is 24 hours. The signing key is HMAC-SHA-256

---

## Lifecycle of an assessment attempt (the event flow)

This is the most interesting moving part of the system. We do **not** make the
student wait for Gemini.

1. **Student submits** answers via `POST /api/v1/assessments/{id}/attempts`.
2. `AttemptService.submitAttempt` (inside a `@Transactional`):
   - validates the student has applied to the linked job offer,
   - validates they haven't already submitted,
   - persists the `AssessmentAttempt` with status `PENDING_AI_EVALUATION`
     and its cascading `Answer`s,
   - publishes an `AttemptSubmittedEvent(savedAttempt.getId())`,
   - immediately returns `AttemptResponseDTO` to the HTTP client.
3. `AiEvaluationService.evaluateAttempt`, annotated `@Async @EventListener`,
   picks up the event **on a different thread**:
   - reloads the attempt,
   - builds the Gemini prompt from the questions + answers,
   - POSTs to the Gemini API via `RestTemplate`,
   - parses the JSON-in-JSON response (Gemini wraps the model's JSON in its own
     envelope, sometimes inside ```` ```json ```` fences — handled),
   - updates the attempt with `totalScore`, `globalFeedback`, status
     `COMPLETED`, and saves.
   - On any failure: status → `AI_EVALUATION_FAILED` (so future retry logic
     has something to look for).
4. The company can later **poll** results via
   `GET /api/v1/job-offers/{id}/attempts` (sorted by score desc) and
   **notify** top candidates by email via the notification endpoints.

`@EnableAsync` lives on the main application class; without it, the event
listener would run synchronously on the request thread.

---

## DTOs

DTOs are split by intent:

### Request DTOs (incoming)

| DTO | Used by | Purpose |
|---|---|---|
| `UserRegisterDTO`        | `POST /auth/register/user`     | Sign up a student |
| `CompanyRegisterDTO`     | `POST /auth/register/company`  | Sign up an employer |
| `LoginRequestDTO`        | `POST /auth/login`             | Authenticate; carries `accountType` |
| `JobOfferCreateDTO`      | `POST /job-offers`             | Publish a vacancy |
| `ApplicationRequestDTO`  | `POST /applications`           | Apply to a vacancy |
| `AssessmentCreateDTO`    | `POST /assessments`            | Create an assessment (required `jobOfferId`) |
| `QuestionCreateDTO`      | `POST /assessments/{id}/questions` | Add a question to an assessment |
| `AnswerRequestDTO`       | nested inside `AttemptRequestDTO` | One answer to one question |
| `AttemptRequestDTO`      | `POST /assessments/{id}/attempts` | Bulk submit all answers for an attempt |

### Response DTOs (outgoing)

| DTO | Returned by |
|---|---|
| `AuthResponseDTO`        | All auth endpoints — `{token, id, role}` |
| `JobOfferResponseDTO`    | Paginated list of offers |
| `JobOfferDetailDTO`      | Single offer with company info |
| `ApplicationResponseDTO` | Application + student snapshot for the company UI |
| `AssessmentDetailDTO`    | Assessment with its questions |
| `QuestionResponseDTO`    | Single question (id + statement, no answer key leaked) |
| `AttemptResponseDTO`     | Receipt returned right after submitting an attempt |
| `CandidateResultDTO`     | Per-candidate row in the company's ranked results view |

### Removed DTOs

Four DTOs from the original codebase were unreferenced anywhere and have been
deleted: `AnswerSubmitDTO`, `AttemptResultDTO`, `AiFeedbackDTO`, `AttemptStartDTO`.

---

## Exceptions and HTTP status codes

All exceptions follow a uniform JSON body by `GlobalExceptionHandler`:

```json
{
  "timestamp": "2026-05-25T14:33:01.123",
  "status": 404,
  "error": "Not Found",
  "message": "Job Offer not found"
}
```

| Exception                              | HTTP | When                                                              |
|----------------------------------------|------|-------------------------------------------------------------------|
| `ResourceNotFoundException`            | 404  | Entity lookup by id/email failed                                  |
| `EmailAlreadyExistsException`          | 409  | Registration with a taken email                                   |
| `DuplicateApplicationException`        | 409  | A student applies twice to the same offer                         |
| `NoVacanciesLeftException`             | 400  | Offer already at its vacancy cap                                  |
| `AssessmentNotStartedException`        | 400  | Student tries to view/submit an assessment without having applied |
| `AssessmentAlreadyCompletedException`  | 400  | Student tries to submit the same assessment twice                 |
| `IllegalArgumentException`             | 400  | Bad `accountType`, malformed inputs not caught by validation      |
| `MethodArgumentNotValidException`      | 400  | `@Valid` failure; response includes a `fieldErrors` map           |
| `InvalidCredentialsException`          | 401  | Wrong email/password at login                                     |
| `ForbiddenOperationException`          | 403  | Acting on a resource you don't own                                |
| `AiEvaluationFailedException`          | 503  | Reserved for AI outages                                           |
| Anything else                          | 500  | -----                                                             |

---

## Endpoints reference

Base URL: `http://localhost:8080`. All non-auth endpoints require a Bearer JWT.

### Auth — `/api/v1/auth`

| Method | Path                | Auth | Body                  | Returns |
|--------|---------------------|------|-----------------------|---------|
| POST   | `/register/user`    | —    | `UserRegisterDTO`     | `AuthResponseDTO` (201) |
| POST   | `/register/company` | —    | `CompanyRegisterDTO`  | `AuthResponseDTO` (201) |
| POST   | `/login`            | —    | `LoginRequestDTO`     | `AuthResponseDTO` (200) |

### Job offers — `/api/v1/job-offers`

| Method | Path                  | Auth         | Body                | Returns |
|--------|-----------------------|--------------|---------------------|---------|
| GET    | `/`                   | public       | —                   | `Page<JobOfferResponseDTO>` |
| GET    | `/{id}`               | public       | —                   | `JobOfferDetailDTO` |
| POST   | `/`                   | ROLE_COMPANY | `JobOfferCreateDTO` | `JobOfferDetailDTO` (201) |
| GET    | `/{id}/attempts`      | ROLE_COMPANY | —                   | `List<CandidateResultDTO>` (ranked) |
| GET    | `/{id}/applications`  | ROLE_COMPANY | —                   | `List<ApplicationResponseDTO>` |

### Applications — `/api/v1/applications`

| Method | Path  | Auth      | Body                   | Returns |
|--------|-------|-----------|------------------------|---------|
| POST   | `/`   | ROLE_USER | `ApplicationRequestDTO`| `ApplicationResponseDTO` (201) |

### Assessments — `/api/v1/assessments`

| Method | Path                  | Auth         | Body                | Returns |
|--------|-----------------------|--------------|---------------------|---------|
| POST   | `/`                   | ROLE_COMPANY | `AssessmentCreateDTO` | `AssessmentDetailDTO` (201) |
| POST   | `/{id}/questions`     | ROLE_COMPANY | `QuestionCreateDTO`   | `QuestionResponseDTO` (201) |
| GET    | `/{id}`               | authenticated | —                    | `AssessmentDetailDTO` (USER must have applied; COMPANY must own it) |
| POST   | `/{id}/attempts`      | ROLE_USER    | `AttemptRequestDTO`   | `AttemptResponseDTO` (201) |

### Notifications — `/api/v1/company/assessments`

| Method | Path                              | Auth         | Body | Effect |
|--------|-----------------------------------|--------------|------|--------|
| POST   | `/{assessmentId}/notify-user`     | ROLE_COMPANY | `{userEmail, message}` | Sends an HTML email to one candidate |
| POST   | `/{assessmentId}/notify-top`      | ROLE_COMPANY | `{limit, message}`     | Sends an HTML email to the top-N ranked candidates |

---

## Notes on design decisions

- **Two separate identity tables (`users` and `companies`)** — chosen
  intentionally so each role can evolve independently (companies need
  description/branding fields, students need GitHub/general-score fields).
  The JWT carries the role and `JwtAuthenticationFilter` picks the right
  repository on each request.

- **Async AI evaluation via events** — keeps the HTTP submission fast (the
  student gets an immediate 201) while the Gemini call (5–15 s) runs on a
  separate thread. `AssessmentAttempt.status` exposes the state so the
  frontend can poll.

- **ModelMapper in `STRICT` mode** with skip-null and field-only access —
  avoids accidental mismatches between similarly-named fields and prevents
  null overrides during partial maps.

- **`spring.jpa.open-in-view=false`** — closes the persistence session at
  the end of the service layer, which forces all lazy-loading to be intentional
  and explicit. Services already pre-fetch what controllers need.

- **`Result` entity kept but unused** — schema is ready for per-answer
  scoring; current AI flow aggregates feedback at the attempt level. Drop
  if you don't want it.

---


Railway : proyecto-1-team-tim-production.up.railway.app