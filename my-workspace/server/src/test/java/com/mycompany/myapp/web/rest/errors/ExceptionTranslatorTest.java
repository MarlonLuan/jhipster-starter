package com.mycompany.myapp.web.rest.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.mock;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.ServletException;
import java.io.Serial;
import java.net.URI;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Stream;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.hibernate.query.sqm.UnknownPathException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import tech.jhipster.config.JHipsterConstants;
import tech.jhipster.web.rest.errors.ProblemDetailWithCause;

class ExceptionTranslatorTest {

    private static final String CLASS_NAME_DETAIL = "Failed to map to java.lang.String";

    private final ExceptionTranslator exceptionTranslator = new ExceptionTranslator(new MockEnvironment());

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

    private ProblemDetailWithCause problemOf(Throwable exception) {
        return exceptionTranslator.wrapAndCustomizeProblem(exception, request());
    }

    private static ServletWebRequest request() {
        return new ServletWebRequest(new MockHttpServletRequest());
    }

    private static Stream<Arguments> productionDetails() {
        return Stream.of(
            arguments(new HttpMessageConversionException("test"), "Unable to convert http message"),
            arguments(new IllegalStateException(new UnknownPathException("test")), "Invalid sort property"),
            arguments(new DataIntegrityViolationException("test"), "Data integrity violation"),
            arguments(new DataAccessResourceFailureException("test"), "Failure during data access"),
            arguments(new IllegalStateException(), null)
        );
    }

    @ParameterizedTest
    @MethodSource("productionDetails")
    void shouldTellInProductionTheKindOfAnException(Throwable exception, String detail) {
        assertThat(detailWithProfile(JHipsterConstants.SPRING_PROFILE_PRODUCTION, exception)).isEqualTo(detail);
    }

    @Test
    void shouldTellTheMessageOfAConcurrencyFailureThatIsTheCause() {
        var problem = problemOf(new IllegalStateException(new ConcurrencyFailureException("test")));

        assertThat(problem.getProperties()).containsEntry("message", ErrorConstants.ERR_CONCURRENCY_FAILURE);
    }

    @Test
    void shouldTellAFailureOfTheAuthenticationFromARefusedOne() {
        var refused = new InternalAuthenticationServiceException("test", new BadCredentialsException("test"));

        assertThat(problemOf(refused).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(problemOf(new InternalAuthenticationServiceException("test")).getStatus()).isEqualTo(
            HttpStatus.INTERNAL_SERVER_ERROR.value()
        );
    }

    @Test
    void shouldAnswerABadRequestWhenTheStatementOfAForeignKeyIsUnknown() {
        var violation = new ConstraintViolationException("test", new SQLException(), null, ConstraintKind.FOREIGN_KEY, "fk_test");
        var problem = problemOf(new DataIntegrityViolationException("test", violation));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getProperties()).containsEntry("message", ErrorConstants.ERR_DATA_INTEGRITY_VIOLATION);
    }

    @Test
    void shouldTellTheCodeOfAFieldErrorWithoutAMessage() throws Exception {
        var binding = new BeanPropertyBindingResult(new Object(), "author");
        binding.addError(new FieldError("author", "name", null, false, new String[] { "NotNull" }, null, " "));
        var parameter = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);

        assertThat(problemOf(new MethodArgumentNotValidException(parameter, binding)).getProperties().get("fieldErrors"))
            .asInstanceOf(InstanceOfAssertFactories.list(FieldErrorVM.class))
            .extracting(FieldErrorVM::getField, FieldErrorVM::getMessage)
            .containsExactly(tuple("name", "NotNull"));
    }

    @Test
    void shouldAcceptAParameterErrorWithoutACode() throws Exception {
        var method = Object.class.getMethod("equals", Object.class);
        List<MessageSourceResolvable> errors = List.of(
            new DefaultMessageSourceResolvable(null, "without codes"),
            new DefaultMessageSourceResolvable(new String[0], "with no code")
        );
        var result = new ParameterValidationResult(new MethodParameter(method, 0), null, errors, null, null, null, (e, type) -> null);
        var exception = new HandlerMethodValidationException(MethodValidationResult.create(this, method, List.of(result)));

        assertThat(problemOf(exception).getProperties().get("fieldErrors"))
            .asInstanceOf(InstanceOfAssertFactories.list(FieldErrorVM.class))
            .extracting(FieldErrorVM::getMessage, FieldErrorVM::getCode)
            .containsExactly(tuple("without codes", null), tuple("with no code", null));
    }

    @Test
    void shouldKeepWhatTheProblemAlreadyTells() {
        var problem = ProblemDetailWithCause.ProblemDetailWithCauseBuilder.instance().withStatus(400).build();
        problem.setProperty("path", "/test");
        problem.setProperty("fieldErrors", List.of());

        var customized = exceptionTranslator.customizeProblem(problem, new IllegalStateException("test"), null);

        assertThat(customized.getProperties()).containsEntry("path", "/test").containsEntry("fieldErrors", List.of());
    }

    @Test
    void shouldCompleteAProblemWithoutStatusNorRequest() {
        var problem = ProblemDetailWithCause.ProblemDetailWithCauseBuilder.instance().withStatus(0).build();

        var customized = exceptionTranslator.customizeProblem(problem, new AccessDeniedException("test"), null);

        assertThat(customized.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(customized.getProperties()).containsEntry("path", URI.create("about:blank"));
        assertThat(
            exceptionTranslator.wrapAndCustomizeProblem(new IllegalStateException(), mock(NativeWebRequest.class)).getProperties()
        ).containsEntry("path", URI.create(""));
    }

    @Test
    void shouldAnswerAFailureOfTheAuthenticationWithoutStatusAsAServerError() {
        var problem = ProblemDetailWithCause.ProblemDetailWithCauseBuilder.instance().withStatus(0).build();

        var customized = exceptionTranslator.customizeProblem(problem, new InternalAuthenticationServiceException("test"), null);

        assertThat(customized.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
    }

    @Test
    void shouldCompleteAProblemWithoutTypeNorTitle() {
        // An unknown status has no reason phrase to be the title
        var problem = ProblemDetailWithCause.ProblemDetailWithCauseBuilder.instance().withStatus(499).build();
        problem.setType(null);

        var customized = exceptionTranslator.customizeProblem(problem, new AnnotatedException(), null);

        assertThat(customized.getType()).isEqualTo(ErrorConstants.DEFAULT_TYPE);
        assertThat(customized.getTitle()).isEqualTo("test reason");
    }

    @Test
    void shouldTellTheCausesOnlyWhenTheyAreEnabled() {
        var request = request();
        var translatorWithCauses = new ExceptionTranslator(new MockEnvironment()) {
            @Override
            protected boolean isCausalChainEnabled() {
                return true;
            }
        };
        var exception = new IllegalStateException("test", new AccessDeniedException("test cause"));

        assertThat(exceptionTranslator.wrapAndCustomizeProblem(exception, request).getCause()).isNull();
        assertThat(translatorWithCauses.wrapAndCustomizeProblem(exception, request).getCause().getStatus()).isEqualTo(
            HttpStatus.FORBIDDEN.value()
        );
    }

    @ResponseStatus(code = HttpStatus.BAD_REQUEST, reason = "test reason")
    private static class AnnotatedException extends RuntimeException {

        @Serial
        private static final long serialVersionUID = 1L;
    }
}
