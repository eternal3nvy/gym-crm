package com.epam.gym;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ProfileConfigurationTest {
    @Test
    void configuresSeparateDatabasePropertiesAndAvoidsSeedingNonLocalProfiles() {
        assertProfileDatabase("local", "DB", true);
        assertProfileDatabase("dev", "DEV_DB", false);
        assertProfileDatabase("stg", "STG_DB", false);
        assertProfileDatabase("prod", "PROD_DB", false);
    }

    private void assertProfileDatabase(final String profile, final String variablePrefix,
                                       final boolean initializesDatabase) {
        final String url = "jdbc:postgresql://db-" + profile + ":5432/gym_crm_" + profile;
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withPropertyValues(
                        "spring.profiles.active=" + profile,
                        variablePrefix + "_URL=" + url,
                        variablePrefix + "_USERNAME=" + profile + "-user",
                        variablePrefix + "_PASSWORD=" + profile + "-password"
                )
                .run(context -> {
                    assertThat(context.getEnvironment().getProperty("spring.datasource.url")).isEqualTo(url);
                    assertThat(context.getEnvironment().getProperty("spring.datasource.username"))
                            .isEqualTo(profile + "-user");
                    assertThat(context.getEnvironment().getProperty("spring.datasource.password"))
                            .isEqualTo(profile + "-password");
                    assertThat(context.getEnvironment().getProperty("spring.sql.init.mode"))
                            .isEqualTo(initializesDatabase ? "always" : "never");
                });
    }
}
