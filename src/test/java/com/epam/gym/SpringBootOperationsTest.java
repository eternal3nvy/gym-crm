package com.epam.gym;

import com.epam.gym.health.ProfileStorageHealthIndicator;
import com.epam.gym.health.TrainingTypeCatalogHealthIndicator;
import com.epam.gym.service.event.TraineeRegisteredEvent;
import com.epam.gym.service.event.TrainerRegisteredEvent;
import com.epam.gym.service.event.TrainingCreatedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import io.micrometer.core.instrument.MeterRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SpringBootOperationsTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MeterRegistry meterRegistry;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private HealthEndpoint healthEndpoint;

    @Autowired
    private ProfileStorageHealthIndicator profileStorageHealthIndicator;

    @Autowired
    private TrainingTypeCatalogHealthIndicator trainingTypeCatalogHealthIndicator;

    @Test
    void startsWithHealthyCustomIndicatorsAndExposesActuatorHealth() throws Exception {
        assertThat(healthEndpoint.health().getStatus()).isEqualTo(Status.UP);
        assertThat(profileStorageHealthIndicator.health().getStatus()).isEqualTo(Status.UP);
        assertThat(trainingTypeCatalogHealthIndicator.health().getStatus()).isEqualTo(Status.UP);

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void exposesOpenApiSpecificationAndSwaggerUi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value(org.hamcrest.Matchers.startsWith("3.")))
                .andExpect(jsonPath("$.paths['/api/trainees'].post").exists())
                .andExpect(jsonPath("$.paths['/api/trainings'].post").exists());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Swagger UI")));
    }

    @Test
    void exportsMicrometerCountersThroughPrometheus() throws Exception {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> eventPublisher.publishEvent(new TraineeRegisteredEvent()));
        transaction.executeWithoutResult(status -> eventPublisher.publishEvent(new TrainerRegisteredEvent()));
        transaction.executeWithoutResult(status -> eventPublisher.publishEvent(new TrainingCreatedEvent()));
        transaction.executeWithoutResult(status -> {
            eventPublisher.publishEvent(new TraineeRegisteredEvent());
            status.setRollbackOnly();
        });

        assertThat(meterRegistry.get("gym.trainee.registrations").counter().count()).isEqualTo(1.0);
        assertThat(meterRegistry.get("gym.trainer.registrations").counter().count()).isEqualTo(1.0);
        assertThat(meterRegistry.get("gym.training.sessions").counter().count()).isEqualTo(1.0);

        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "gym_trainee_registrations_total 1.0")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "gym_trainer_registrations_total 1.0")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "gym_training_sessions_total 1.0")));
    }

    @Test
    void resolvesBeanValidationMessagesWithAcceptLanguage() throws Exception {
        mockMvc.perform(get("/api/auth/login")
                        .param("username", "")
                        .param("password", "secret")
                        .header("Accept-Language", "en-US"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").value("Username is required."));
    }
}
