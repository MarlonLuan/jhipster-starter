package com.mycompany.myapp.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

/**
 * Tests the address the application listens on in the dev profile, by its own file: the one of the tests has an address too.
 */
class DevelopmentServerAddressTest {

    private final MockEnvironment environment = new MockEnvironment();

    @BeforeEach
    void setup() throws IOException {
        new YamlPropertySourceLoader()
            .load("dev", new ClassPathResource("config/application-dev.yml"))
            .forEach(environment.getPropertySources()::addLast);
    }

    @Test
    void onlyThisComputerReachesTheApplication() {
        assertThat(serverAddress()).matches(InetAddress::isLoopbackAddress);
    }

    @Test
    void theContainerImageOpensTheApplication() {
        environment.setProperty("DEV_SERVER_ADDRESS", "0.0.0.0");

        assertThat(serverAddress()).matches(InetAddress::isAnyLocalAddress);
    }

    private InetAddress serverAddress() {
        return Binder.get(environment).bind("server.address", InetAddress.class).get();
    }
}
