package com.mycompany.myapp.web.rest.errors;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.ServletException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.context.request.ServletWebRequest;
import tech.jhipster.config.JHipsterConstants;
import tech.jhipster.web.rest.errors.ProblemDetailWithCause;

class ExceptionTranslatorTest {

    private static final String CLASS_NAME_DETAIL = "Failed to map to java.lang.String";

    private String detailWithProfile(String profile) {
        return detailWithProfile(profile, new IllegalStateException("Failed", new IllegalArgumentException(CLASS_NAME_DETAIL)));
    }

    private String detailWithProfile(String profile, Throwable exception) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);
        return new ExceptionTranslator(environment)
            .wrapAndCustomizeProblem(exception, new ServletWebRequest(new MockHttpServletRequest()))
            .getDetail();
    }

    @Test
    void shouldNameTheObjectOfAFieldErrorWithoutTheSuffixOfItsDto() {
        assertThat(ExceptionTranslator.objectName("AuthorDTO")).isEqualTo("author");
        assertThat(ExceptionTranslator.objectName("author")).isEqualTo("author");
    }

    @Test
    void shouldReplaceInProductionADetailOfTheCauseWithAClassName() {
        assertThat(detailWithProfile(JHipsterConstants.SPRING_PROFILE_PRODUCTION)).isEqualTo("Unexpected runtime exception");
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "Bean of type org.jhipster.blog.service not found",
            "No qualifying bean of type org.acme.myModule.Service",
            "Cannot cast java.lang.String",
            "Unable to load de.acme.myModule.Service",
            "Annotated with @org.acme.web.Foo",
            "Cannot convert [Lorg.acme.Foo;",
            "Failure in com.mycompany.myapp.service",
        }
    )
    void shouldReplaceInProductionADetailWithAPackageName(String detail) {
        assertThat(detailWithProfile(JHipsterConstants.SPRING_PROFILE_PRODUCTION, causedBy(detail))).isEqualTo(
            "Unexpected runtime exception"
        );
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "Invalid credentials",
            "Use a value, e.g. foo",
            "Requires version 1.2.3",
            "Missing app.yml",
            "Cannot reach www.example.com",
            "Cannot reach example.com.au",
            "Cannot reach my-org.example.com",
            "Cannot send to user@example.org",
            "Cannot reach https://api.example.com/v1/items",
            "See example.org.",
        }
    )
    void shouldKeepInProductionADetailWithoutAPackageName(String detail) {
        assertThat(detailWithProfile(JHipsterConstants.SPRING_PROFILE_PRODUCTION, causedBy(detail))).isEqualTo(detail);
    }

    private static Throwable causedBy(String detail) {
        return new IllegalStateException("Failed", new IllegalArgumentException(detail));
    }

    @Test
    void shouldReplaceInProductionTheDetailOfATransactionThatCantStart() {
        Throwable exception = new CannotCreateTransactionException(
            "Could not open JPA EntityManager for transaction",
            new IllegalStateException("HikariPool-1 - Connection is not available, request timed out after 30000ms")
        );
        assertThat(detailWithProfile(JHipsterConstants.SPRING_PROFILE_PRODUCTION, exception)).isEqualTo("Failure during data access");
    }

    @Test
    void shouldKeepTheDetailOfTheCauseOutOfProduction() {
        assertThat(detailWithProfile(JHipsterConstants.SPRING_PROFILE_DEVELOPMENT)).isEqualTo(CLASS_NAME_DETAIL);
    }

    @Test
    void shouldReplaceInProductionTheDetailOfAnError() {
        assertThat(
            detailWithProfile(JHipsterConstants.SPRING_PROFILE_PRODUCTION, new NoClassDefFoundError("com/mycompany/internal/Foo"))
        ).isEqualTo("Unexpected runtime exception");
    }

    @Test
    void shouldReplaceInProductionTheDetailOfAnErrorWrappedByTheDispatcherServlet() {
        Error error = new NoClassDefFoundError("com/mycompany/internal/Foo");
        assertThat(
            detailWithProfile(JHipsterConstants.SPRING_PROFILE_PRODUCTION, new ServletException("Handler dispatch failed: " + error, error))
        ).isEqualTo("Unexpected runtime exception");
    }

    @Test
    void shouldAnswerAnErrorWithAProblemDetail() {
        ExceptionTranslator exceptionTranslator = new ExceptionTranslator(new MockEnvironment());
        ResponseEntity<Object> response = exceptionTranslator.handleAnyException(
            new AssertionError("test error"),
            new ServletWebRequest(new MockHttpServletRequest())
        );
        assertThat(response).isNotNull();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isInstanceOf(ProblemDetailWithCause.class);
    }

    @Test
    void shouldLogAServerError() {
        List<ILoggingEvent> errors = loggedErrors(new IllegalStateException("test server error"));

        assertThat(errors).hasSize(1);
        assertThat(errors.get(0).getFormattedMessage()).isEqualTo("Answering with the server error 500");
        assertThat(errors.get(0).getThrowableProxy().getMessage()).isEqualTo("test server error");
    }

    @Test
    void shouldNotLogAClientError() {
        assertThat(loggedErrors(new AccessDeniedException("test access denied"))).isEmpty();
    }

    private static List<ILoggingEvent> loggedErrors(Throwable exception) {
        Logger logger = (Logger) LoggerFactory.getLogger(ExceptionTranslator.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            new ExceptionTranslator(new MockEnvironment()).handleAnyException(
                exception,
                new ServletWebRequest(new MockHttpServletRequest())
            );
        } finally {
            logger.detachAppender(appender);
        }
        return appender.list
            .stream()
            .filter(event -> event.getLevel() == Level.ERROR)
            .toList();
    }
}
