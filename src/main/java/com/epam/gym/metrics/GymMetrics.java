package com.epam.gym.metrics;

import com.epam.gym.service.event.TraineeRegisteredEvent;
import com.epam.gym.service.event.TrainerRegisteredEvent;
import com.epam.gym.service.event.TrainingCreatedEvent;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class GymMetrics {
    private final Counter traineeRegistrations;
    private final Counter trainerRegistrations;
    private final Counter trainingsCreated;

    public GymMetrics(final MeterRegistry registry) {
        traineeRegistrations = Counter.builder("gym.trainee.registrations")
                .description("Successfully registered trainee profiles")
                .register(registry);
        trainerRegistrations = Counter.builder("gym.trainer.registrations")
                .description("Successfully registered trainer profiles")
                .register(registry);
        trainingsCreated = Counter.builder("gym.training.sessions")
                .description("Successfully created training sessions")
                .register(registry);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void traineeRegistered(final TraineeRegisteredEvent event) {
        traineeRegistrations.increment();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void trainerRegistered(final TrainerRegisteredEvent event) {
        trainerRegistrations.increment();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void trainingCreated(final TrainingCreatedEvent event) {
        trainingsCreated.increment();
    }
}
