package com.epam.gym.dao.jpa;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.model.Trainee;
import com.epam.gym.model.Trainer;
import com.epam.gym.model.Training;
import com.epam.gym.model.TrainingType;
import com.epam.gym.model.User;
import com.epam.gym.service.ProfileCredentialGenerator;
import com.epam.gym.service.TraineeServiceImpl;
import com.epam.gym.dto.TraineeDto;
import com.epam.gym.mapper.TraineeMapper;
import com.epam.gym.mapper.TrainerMapper;
import com.epam.gym.mapper.TrainingMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JpaDaoIntegrationTest {
    private static AnnotationConfigApplicationContext context;
    private static EntityManagerFactory entityManagerFactory;
    private static EntityManager entityManager;
    private static TransactionTemplate transaction;
    private static TraineeDao traineeDao;
    private static TrainerDao trainerDao;
    private static TrainingDao trainingDao;
    private static TrainingTypeDao trainingTypeDao;

    @BeforeAll
    static void setUp() {
        context = new AnnotationConfigApplicationContext(TestJpaConfig.class);
        entityManagerFactory = context.getBean(EntityManagerFactory.class);
        entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        transaction = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        traineeDao = context.getBean(TraineeDao.class);
        trainerDao = context.getBean(TrainerDao.class);
        trainingDao = context.getBean(TrainingDao.class);
        trainingTypeDao = context.getBean(TrainingTypeDao.class);
    }

    @AfterAll
    static void tearDown() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void persistsMappingsAndSearchesWithOptionalFilters() {
        final var fixture = createFixture();
        final var training = new Training();
        training.setTrainee(fixture.trainee);
        training.setTrainer(fixture.trainer);
        training.setTrainingType(fixture.trainingType);
        training.setTrainingName("Morning Cardio");
        training.setTrainingDate(LocalDate.of(2026, 11, 20));
        training.setTrainingDuration(45);
        final var savedTraining = transaction.execute(status -> trainingDao.save(training));

        final var byUsername = traineeDao.findByUsername(fixture.trainee.getUsername()).orElseThrow();
        assertEquals(fixture.trainer.getId(), byUsername.getTrainers().iterator().next().getId());
        assertEquals("Coach " + fixture.suffix, trainerDao.findByUsername(
                fixture.trainer.getUsername()).orElseThrow().getFirstName());

        final var traineeResults = trainingDao.findTraineeTrainings(
                fixture.trainee.getUsername(),
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30),
                "Coach " + fixture.suffix,
                fixture.trainingType.getName());
        final var trainerResults = trainingDao.findTrainerTrainings(
                fixture.trainer.getUsername(), null, null, fixture.trainee.getFirstName());

        assertEquals(1, traineeResults.size());
        assertEquals(1, trainerResults.size());
        assertEquals(savedTraining.getId(), traineeResults.getFirst().getId());
        assertTrue(trainingTypeDao.findByName(fixture.trainingType.getName()).isPresent());
        assertTrue(trainingTypeDao.findAll().stream()
                .anyMatch(type -> type.getName().equals(fixture.trainingType.getName())));
    }

    @Test
    void findsTrainersNotAssignedToTrainee() {
        final var fixture = createFixture();
        final var unassigned = transaction.execute(status -> {
            final var trainer = createTrainer("Unassigned " + fixture.suffix, fixture.trainingType);
            return trainer.getId();
        });

        final var results = traineeDao.findUnassignedTrainers(fixture.trainee.getUsername());
        assertTrue(results.stream().anyMatch(trainer -> trainer.getId().equals(unassigned)));
        assertFalse(results.stream().anyMatch(trainer -> trainer.getId().equals(fixture.trainer.getId())));
        assertTrue(traineeDao.findUnassignedTrainers("missing-" + fixture.suffix).isEmpty());
    }

    @Test
    void deletingTraineeRemovesItsTrainingsAndUser() {
        final var fixture = createFixture();
        final var training = new Training();
        training.setTrainee(fixture.trainee);
        training.setTrainer(fixture.trainer);
        training.setTrainingType(fixture.trainingType);
        training.setTrainingName("Delete cascade");
        training.setTrainingDate(LocalDate.of(2026, 11, 21));
        training.setTrainingDuration(30);
        final var savedTraining = transaction.execute(status -> trainingDao.save(training));

        transaction.executeWithoutResult(status ->
                assertTrue(traineeDao.deleteByUsername(fixture.trainee.getUsername())));
        assertTrue(traineeDao.findByUsername(fixture.trainee.getUsername()).isEmpty());
        assertTrue(trainingDao.findById(savedTraining.getId()).isEmpty());
        final var remainingUserCount = transaction.execute(status -> entityManager.createQuery("""
                        select count(user) from User user where user.username = :username
                        """, Long.class)
                .setParameter("username", fixture.trainee.getUsername())
                .getSingleResult());
        assertEquals(0L, remainingUserCount);
    }

    @Test
    void rollsBackUserInsertWhenCreatingTraineeFailsOnDuplicateUsername() {
        final var duplicateUsername = "duplicate-" + UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            final var existingUser = createUser("Existing");
            existingUser.setUsername(duplicateUsername);
            entityManager.persist(existingUser);
        });

        final var credentialGenerator = new ProfileCredentialGenerator(traineeDao, trainerDao) {
            @Override
            public String generateUsername(final String firstName, final String lastName) {
                return duplicateUsername;
            }
        };
        final var service = new TraineeServiceImpl(traineeDao, trainerDao, credentialGenerator,
                org.mockito.Mockito.mock(TraineeMapper.class),
                org.mockito.Mockito.mock(TrainerMapper.class),
                org.mockito.Mockito.mock(TrainingMapper.class),
                event -> { });
        final var trainee = new TraineeDto.RegistrationRequest("New", "Trainee", null, null);

        assertThrows(RuntimeException.class, () -> transaction.execute(status -> service.createTrainee(trainee)));

        final var counts = transaction.execute(status -> entityManager.createQuery("""
                        select count(user) from User user where user.username = :username
                        """, Long.class)
                .setParameter("username", duplicateUsername)
                .getSingleResult());
        assertEquals(1L, counts);
        assertTrue(traineeDao.findByUsername(duplicateUsername).isEmpty());
    }

    private Fixture createFixture() {
        return transaction.execute(status -> {
            final var suffix = UUID.randomUUID().toString().substring(0, 8);
            final var type = new TrainingType("TestType-" + suffix);
            entityManager.persist(type);
            final var trainer = createTrainer("Coach " + suffix, type);
            final var trainee = new Trainee();
            trainee.setUser(createUser("Trainee " + suffix));
            trainee.setDateOfBirth(LocalDate.of(1999, 1, 1));
            trainee.setAddress("Test Address");
            trainee.addTrainer(trainer);
            entityManager.persist(trainee);
            entityManager.flush();
            return new Fixture(suffix, trainee, trainer, type);
        });
    }

    private Trainer createTrainer(final String name, final TrainingType type) {
        final var trainer = new Trainer();
        trainer.setUser(createUser(name));
        trainer.setSpecialization(type);
        entityManager.persist(trainer);
        entityManager.flush();
        return trainer;
    }

    private User createUser(final String name) {
        final var user = new User();
        user.setFirstName(name);
        user.setLastName("User");
        user.setUsername(name.replace(' ', '.') + "." + UUID.randomUUID().toString().substring(0, 8));
        user.setPassword("TestPassword123");
        user.setActive(true);
        return user;
    }

    private record Fixture(String suffix, Trainee trainee, Trainer trainer, TrainingType trainingType) {
    }

    @Configuration
    @ComponentScan(basePackageClasses = {
            TraineeJpaDao.class, TrainerJpaDao.class, TrainingJpaDao.class, TrainingTypeJpaDao.class
    })
    static class TestJpaConfig {
        @Bean
        DataSource dataSource() {
            final var dataSource = new DriverManagerDataSource();
            dataSource.setDriverClassName("org.h2.Driver");
            dataSource.setUrl("jdbc:h2:mem:gym-test;DB_CLOSE_DELAY=-1");
            dataSource.setUsername("sa");
            dataSource.setPassword("");
            return dataSource;
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(final DataSource dataSource) {
            final var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(dataSource);
            factory.setPackagesToScan("com.epam.gym.model");
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of(
                    "hibernate.hbm2ddl.auto", "create-drop"
            ));
            return factory;
        }

        @Bean
        PlatformTransactionManager transactionManager(final EntityManagerFactory entityManagerFactory) {
            return new JpaTransactionManager(entityManagerFactory);
        }
    }
}
