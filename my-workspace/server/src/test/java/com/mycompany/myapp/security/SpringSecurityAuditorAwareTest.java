package com.mycompany.myapp.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.config.Constants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Unit tests for the {@link SpringSecurityAuditorAware} class.
 */
class SpringSecurityAuditorAwareTest {

    private final SpringSecurityAuditorAware auditorAware = new SpringSecurityAuditorAware();

    @BeforeEach
    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void givesTheSystemWithoutAUser() {
        assertThat(auditorAware.getCurrentAuditor()).contains(Constants.SYSTEM);
    }

    @Test
    void givesTheCurrentUser() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("user", "password"));

        assertThat(auditorAware.getCurrentAuditor()).contains("user");
    }
}
