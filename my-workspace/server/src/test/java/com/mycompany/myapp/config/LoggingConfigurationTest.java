package com.mycompany.myapp.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import tech.jhipster.config.JHipsterProperties;
import tech.jhipster.config.logging.LoggingUtils;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Unit tests for the {@link LoggingConfiguration} class.
 */
class LoggingConfigurationTest {

    private final JHipsterProperties properties = new JHipsterProperties();
    private final ObjectMapper mapper = JsonMapper.builder().build();
    private MockedStatic<LoggingUtils> loggingUtils;

    @BeforeEach
    void setup() {
        loggingUtils = mockStatic(LoggingUtils.class);
    }

    @AfterEach
    void cleanup() {
        loggingUtils.close();
    }

    @Test
    void keepsTheLogsOfTheConfigurationFile() {
        configure();

        loggingUtils.verifyNoInteractions();
    }

    @Test
    void writesTheConsoleInJson() {
        properties.getLogging().setUseJsonFormat(true);

        configure();

        var customFields = ArgumentCaptor.forClass(String.class);
        loggingUtils.verify(() -> LoggingUtils.addJsonConsoleAppender(any(), customFields.capture()));
        loggingUtils.verify(() -> LoggingUtils.addContextListener(any(), eq(customFields.getValue()), eq(properties.getLogging())));
        loggingUtils.verifyNoMoreInteractions();
        assertThat(mapper.readValue(customFields.getValue(), Map.class))
            .containsEntry("app_name", "application")
            .containsEntry("app_port", "8080");
    }

    @Test
    void sendsTheLogsToLogstash() {
        properties.getLogging().getLogstash().setEnabled(true);

        configure();

        var customFields = ArgumentCaptor.forClass(String.class);
        loggingUtils.verify(() ->
            LoggingUtils.addLogstashTcpSocketAppender(any(), customFields.capture(), eq(properties.getLogging().getLogstash()))
        );
        loggingUtils.verify(() -> LoggingUtils.addContextListener(any(), eq(customFields.getValue()), eq(properties.getLogging())));
        loggingUtils.verifyNoMoreInteractions();
        assertThat(mapper.readValue(customFields.getValue(), Map.class))
            .containsEntry("app_name", "application")
            .containsEntry("app_port", "8080");
    }

    private void configure() {
        new LoggingConfiguration("application", "8080", properties, mapper);
    }
}
