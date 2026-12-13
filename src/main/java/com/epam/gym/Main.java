package com.epam.gym;

import com.epam.gym.config.AppConfig;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.TimeZone;

public class Main {
    public static void main(final String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(AppConfig.class)) {
        }
    }
}
