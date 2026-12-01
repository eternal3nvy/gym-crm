package com.epam.gym;

import com.epam.gym.config.AppConfig;
import com.epam.gym.facade.GymFacade;
import com.epam.gym.model.Trainee;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;
import java.util.TimeZone;

public class Main {
    public static void main(final String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(AppConfig.class)) {
            final var facade = context.getBean(GymFacade.class);
            final var trainee = new Trainee();
            trainee.setFirstName("Test");
            trainee.setLastName("Trainee");
            trainee.setDateOfBirth(LocalDate.of(2000, 1, 1));
            trainee.setAddress("Test address");

            final Trainee createdTrainee = facade.createTrainee(trainee);
        }
    }
}
