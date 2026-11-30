# Gym CRM

A Spring Core module that manages gym trainees, trainers, and training sessions using PostgreSQL, JPA, and Hibernate.

## Project Structure

- `src/main/java/com/epam/gym/model/` - Domain objects: `User`, `Trainee`, `Trainer`, `Training`, and `TrainingType`.
- `src/main/java/com/epam/gym/dao/` - DAO interfaces for entity CRUD and username lookup operations.
- `src/main/java/com/epam/gym/dao/jpa/` - EntityManager-based DAO implementations and Criteria API searches.
- `src/main/java/com/epam/gym/service/` - Business operations for trainees, trainers, trainings, and profile credentials.
- `src/main/java/com/epam/gym/facade/` - `GymFacade`, providing the main entry point for application operations.
- `src/main/java/com/epam/gym/config/` - Spring Java configuration for JPA, transactions, and SQL initialization.
- `src/main/java/com/epam/gym/exception/` - Application-specific exceptions.
- `src/main/resources/` - Database schema and seed scripts, connection properties, and Logback configuration.
- `src/test/java/com/epam/gym/` - Unit tests for services, DAOs, and Spring context startup.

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

Trainees can be created, updated, selected, and deleted.

### Trainer

Represents a gym instructor and has a one-to-one relationship with `User`.

- `specialization` - The trainer's `TrainingType`

Trainers can be created, updated, and selected.

### Training

Represents a scheduled training session.

- `id` - Unique training identifier
- `traineeId` - Identifier of the participating trainee
- `trainerId` - Identifier of the assigned trainer
- `trainingName` - Name of the training session
- `trainingType` - Category of the training
- `trainingDate` - Date of the session
- `trainingDuration` - Duration in minutes

Trainings can be created and selected.

### TrainingType

Describes a category of training, stored as a separate database row.

- `name` - Unique training category name, such as Cardio or Yoga

## Relationships

- A trainee and a trainer each have a one-to-one `User` profile.
- Trainees and trainers are related many-to-many; a trainee can have multiple trainers.
- A training links one trainee and one trainer and references a `TrainingType`.

### Why is Training Type a separate table?

Training types are stored once in their own table and referenced through a foreign key. This avoids repeating category strings in every training, prevents spelling differences and typos, and lets the database enforce that each value is valid. If a training type is renamed, only its single row needs to change. New types can be added as data without changing a Java enum or redeploying the application.

## Running

The application starts through `com.epam.gym.Main`. On startup, `schema.sql` creates missing tables and indexes, `data.sql` seeds training types and sample profiles/trainings, and Hibernate validates the mappings:

```bash
mvn clean test
mvn exec:java -Dexec.mainClass="com.epam.gym.Main"
```

Start the local PostgreSQL database with Docker Compose:

```bash
docker compose up -d
```

Compose exposes PostgreSQL on port `5433` by default to avoid colliding with an existing local database. Set `DB_URL=jdbc:postgresql://localhost:5433/gym_crm` before starting the application. Override the database port with `POSTGRES_PORT`; `DB_USERNAME` and `DB_PASSWORD` configure the container and the application connection. The Compose volume preserves database data across container restarts.

If PostgreSQL rejects the host JVM's timezone alias during connection startup (for example, `Europe/Kiev`), run Maven with UTC as the JVM timezone:

```powershell
$env:MAVEN_OPTS="-Duser.timezone=UTC"
mvn exec:java -Dexec.mainClass="com.epam.gym.Main"
```
