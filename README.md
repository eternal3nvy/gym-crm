# Gym CRM

A Spring Boot application that manages gym trainees, trainers, and training sessions via a REST API using PostgreSQL and JPA.

## Project Structure

- `src/main/java/com/epam/gym/Main.java` - Spring Boot application entry point.
- `src/main/java/com/epam/gym/controller/` - REST controllers (`AuthController`, `TraineeController`, `TrainerController`, `TrainingController`) exposing 17 endpoints documented with OpenAPI/Swagger annotations.
- `src/main/java/com/epam/gym/dto/` - Domain-grouped Request/Response DTO records (`AuthDto`, `TraineeDto`, `TrainerDto`, `TrainingDto`, `ErrorResponse`) with Jakarta Bean Validation constraints.
- `src/main/java/com/epam/gym/mapper/` - MapStruct interfaces (`TraineeMapper`, `TrainerMapper`, `TrainingMapper`) decoupling JPA entities from the REST layer.
- `src/main/java/com/epam/gym/service/` - Business operations for authentication, trainees, trainers, trainings, and training types.
- `src/main/java/com/epam/gym/dao/` - DAO interfaces and `EntityManager`-based JPA implementations with Criteria API queries.
- `src/main/java/com/epam/gym/model/` - Domain entities: `User`, `Trainee`, `Trainer`, `Training`, and `TrainingType`.
- `src/main/java/com/epam/gym/exception/` - `GlobalExceptionHandler` (`@RestControllerAdvice`) and domain/authentication exceptions.
- `src/main/java/com/epam/gym/filter/` - `RestLoggingFilter` (`OncePerRequestFilter`) providing transaction-level `MDC` tracing (`X-Transaction-Id`) and masked REST call logging.
- `src/main/java/com/epam/gym/health/` - Custom Actuator health indicators for profile storage and the training-type catalog.
- `src/main/java/com/epam/gym/metrics/` - Micrometer business counters exported in Prometheus format.
- `src/main/resources/` - Database schema/seed scripts, Spring message bundles, profile-specific database properties, and Logback configuration.
- `src/test/java/com/epam/gym/` - Unit, `MockMvc`, JPA, and Spring Boot operational tests.

## REST API Endpoints

Interactive API documentation is available at `/swagger-ui/index.html`; the generated OpenAPI specification is at `/v3/api-docs` while the application is running.

### Authentication (`/api/auth`)
- `GET /api/auth/login` - Authenticate user by `username` and `password`
- `PUT /api/auth/login` - Change user password

### Trainees (`/api/trainees`)
- `POST /api/trainees` - Register a new trainee (`201 Created`, returns generated credentials)
- `GET /api/trainees/{username}` - Retrieve trainee profile and assigned trainers
- `PUT /api/trainees/{username}` - Update trainee profile (`username` is immutable)
- `DELETE /api/trainees/{username}` - Hard-delete trainee profile and cascade-delete associated trainings
- `GET /api/trainees/{username}/unassigned-trainers` - List active trainers not assigned to the trainee
- `PUT /api/trainees/{username}/trainers` - Replace trainee's assigned trainers list
- `GET /api/trainees/{username}/trainings` - Filter trainee trainings by `periodFrom`, `periodTo`, `trainerName`, and `trainingType`
- `PATCH /api/trainees/{username}` - Activate or deactivate trainee profile (non-idempotent)

### Trainers (`/api/trainers`)
- `POST /api/trainers` - Register a new trainer (`201 Created`, returns generated credentials)
- `GET /api/trainers/{username}` - Retrieve trainer profile and assigned trainees
- `PUT /api/trainers/{username}` - Update trainer profile (`username` and `specialization` are read-only)
- `GET /api/trainers/{username}/trainings` - Filter trainer trainings by `periodFrom`, `periodTo`, and `traineeName`
- `PATCH /api/trainers/{username}` - Activate or deactivate trainer profile (non-idempotent)

### Trainings & Training Types (`/api`)
- `POST /api/trainings` - Add a new training session
- `GET /api/training-types` - Retrieve the constant list of available training types

## Models

### User

Base profile shared by trainees and trainers.

- `id` - Unique entity identifier
- `firstName` - User's first name
- `lastName` - User's last name
- `username` - Generated as `FirstName.LastName`, with a numeric suffix for duplicates
- `password` - Random 10-character password generated at profile creation
- `active` - Indicates whether the profile is active

### Trainee

Represents a gym member and has a one-to-one relationship with `User`.

- `dateOfBirth` - Trainee's date of birth
- `address` - Contact or home address

Trainees can be created, updated, selected, activated/deactivated, and deleted.

### Trainer

Represents a gym instructor and has a one-to-one relationship with `User`.

- `specialization` - The trainer's `TrainingType`

Trainers can be created, updated, activated/deactivated, and selected.

### Training

Represents a scheduled training session.

- `id` - Unique training identifier
- `trainee` - Participating trainee
- `trainer` - Assigned trainer
- `trainingName` - Name of the training session
- `trainingType` - Category of the training
- `trainingDate` - Date of the session (`yyyy-MM-dd`)
- `trainingDuration` - Duration in minutes

Trainings can be created and selected via REST (updates and deletions are disallowed).

### TrainingType

Describes a category of training, stored as a separate database row.

- `id` - Unique training type identifier
- `name` - Unique training category name, such as Cardio or Yoga

## Relationships

- A trainee and a trainer each have a one-to-one `User` profile.
- Trainees and trainers are related many-to-many; a trainee can have multiple trainers.
- A training links one trainee and one trainer and references a `TrainingType`.

## Running

Start the local PostgreSQL database with Docker Compose:

```bash
docker compose up -d
```

Run the application with the `local` profile (the default):

```bash
mvn spring-boot:run
```

The local profile uses `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` when set; otherwise it connects to the PostgreSQL instance from Docker Compose using the local development defaults. Only the local profile runs `schema.sql` and the demo `data.sql`. The `dev`, `stg`, and `prod` profiles do not initialize or seed databases; provision their schema separately before startup. Hibernate validates the schema on startup.

Select a deployment profile and provide its dedicated database variables. For example, in PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:DEV_DB_URL = "jdbc:postgresql://dev-db-host:5432/gym_crm"
$env:DEV_DB_USERNAME = "gym_crm"
$env:DEV_DB_PASSWORD = "<secret>"
mvn spring-boot:run
```

Use `STG_DB_URL`, `STG_DB_USERNAME`, and `STG_DB_PASSWORD` for `stg`, or `PROD_DB_URL`, `PROD_DB_USERNAME`, and `PROD_DB_PASSWORD` for `prod`. Keep credentials in the deployment's secret store/environment, not in source control.

Actuator exposes `/actuator/health` (including readiness/liveness probes) and `/actuator/prometheus`. Prometheus counters `gym_trainee_registrations_total`, `gym_trainer_registrations_total`, and `gym_training_sessions_total` count successful registration and training creation operations. Health details are not exposed over HTTP.

The existing English validation messages are resolved through Spring Boot's `messages.properties` bundle and honor the request's `Accept-Language` header. Add locale-specific bundles when translations are introduced.

Authentication endpoints retain their current behavior. Spring Security and authorization enforcement are intentionally not included yet; API access remains unauthenticated until that follow-up is implemented.