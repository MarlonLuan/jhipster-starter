package com.mycompany.myapp;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.test.util.ReflectionTestUtils;
import tech.jhipster.config.JHipsterConstants;

/**
 * Unit tests for the {@link ApplicationWebXml} class.
 */
class ApplicationWebXmlTest {

    @Test
    void startsTheApplicationInAServletContainer() {
        var builder = new ApplicationWebXml().configure(new SpringApplicationBuilder());

        assertThat(ReflectionTestUtils.getField(builder.application(), "defaultProperties"))
            .asInstanceOf(InstanceOfAssertFactories.MAP)
            .containsEntry("spring.profiles.default", JHipsterConstants.SPRING_PROFILE_DEVELOPMENT);
        assertThat(builder.build().getAllSources()).containsExactly(JhipsterApp.class);
    }
}
