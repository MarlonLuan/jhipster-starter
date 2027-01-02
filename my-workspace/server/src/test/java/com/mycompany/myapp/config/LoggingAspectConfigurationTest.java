package com.mycompany.myapp.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.aop.logging.LoggingAspect;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tech.jhipster.config.JHipsterConstants;

/**
 * Unit tests for the {@link LoggingAspectConfiguration} class.
 */
class LoggingAspectConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner().withUserConfiguration(
        LoggingAspectConfiguration.class
    );

    @Test
    void logsTheCallsOnlyInDevelopment() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(LoggingAspect.class));
        contextRunner
            .withInitializer(context -> context.getEnvironment().setActiveProfiles(JHipsterConstants.SPRING_PROFILE_DEVELOPMENT))
            .run(context -> assertThat(context).hasSingleBean(LoggingAspect.class));
    }
}
