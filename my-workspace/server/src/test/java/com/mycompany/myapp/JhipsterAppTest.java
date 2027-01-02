package com.mycompany.myapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.net.InetAddress;
import java.net.UnknownHostException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.mock.env.MockEnvironment;
import tech.jhipster.config.JHipsterConstants;

/**
 * Unit tests for the {@link JhipsterApp} class.
 */
@ExtendWith(OutputCaptureExtension.class)
class JhipsterAppTest {

    private static final String MISCONFIGURED = "You have misconfigured your application!";

    private final MockEnvironment env = new MockEnvironment()
        .withProperty("spring.application.name", "application")
        .withProperty("server.port", "8080");

    @Test
    void acceptsTheDevelopmentProfile(CapturedOutput output) {
        env.setActiveProfiles(JHipsterConstants.SPRING_PROFILE_DEVELOPMENT);

        new JhipsterApp(env).initApplication();

        assertThat(output).doesNotContain(MISCONFIGURED);
    }

    @Test
    void tellsTheProfilesThatDoNotRunTogether(CapturedOutput output) {
        env.setActiveProfiles(
            JHipsterConstants.SPRING_PROFILE_DEVELOPMENT,
            JHipsterConstants.SPRING_PROFILE_PRODUCTION,
            JHipsterConstants.SPRING_PROFILE_CLOUD
        );

        new JhipsterApp(env).initApplication();

        assertThat(output).contains("'dev' and 'prod' profiles", "'dev' and 'cloud' profiles");
    }

    @Test
    void tellsTheAddressesOfTheApplication(CapturedOutput output) {
        env.setDefaultProfiles("default-profile");

        start();

        assertThat(output).contains("Application 'application' is running!", "http://localhost:8080/", "default-profile");
    }

    @Test
    void tellsTheAddressesOfAConfiguredApplication(CapturedOutput output) {
        env.setActiveProfiles("active-profile");
        env.setProperty("server.ssl.key-store", "keystore.p12");
        env.setProperty("server.servlet.context-path", "/context");

        try (var inetAddress = mockStatic(InetAddress.class)) {
            inetAddress.when(InetAddress::getLocalHost).thenThrow(new UnknownHostException());
            start();
        }

        assertThat(output).contains("The host name could not be determined", "https://localhost:8080/context", "active-profile");
    }

    @Test
    void tellsTheAddressItListensOn(CapturedOutput output) {
        env.setProperty("server.address", "192.0.2.1");

        start();

        assertThat(output).contains("http://192.0.2.1:8080/");
    }

    @Test
    void tellsTheAddressOfTheNetworkWhenItListensOnEveryAddress(CapturedOutput output) throws Exception {
        var networkAddress = InetAddress.getByName("192.0.2.1");
        env.setProperty("server.address", "0.0.0.0");

        try (var inetAddress = mockStatic(InetAddress.class)) {
            inetAddress.when(InetAddress::getLocalHost).thenReturn(networkAddress);
            start();
        }

        assertThat(output).contains("http://192.0.2.1:8080/").doesNotContain("0.0.0.0");
    }

    private void start() {
        var context = mock(ConfigurableApplicationContext.class);
        when(context.getEnvironment()).thenReturn(env);
        try (
            var application = mockConstruction(SpringApplication.class, (mock, creation) ->
                when(mock.run(any(String[].class))).thenReturn(context)
            )
        ) {
            JhipsterApp.main(new String[] {});
            assertThat(application.constructed()).hasSize(1);
        }
    }
}
