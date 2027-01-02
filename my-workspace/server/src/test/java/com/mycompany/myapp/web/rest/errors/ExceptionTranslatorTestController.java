package com.mycompany.myapp.web.rest.errors;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.sql.SQLException;
import org.hibernate.PropertyValueException;
import org.hibernate.TransientObjectException;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.hibernate.exception.DataException;
import org.hibernate.query.sqm.UnknownPathException;
import org.springdoc.api.OpenApiResourceNotFoundException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectRetrievalFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/exception-translator-test")
public class ExceptionTranslatorTestController {

    @GetMapping("/concurrency-failure")
    public void concurrencyFailure() {
        throw new ConcurrencyFailureException("test concurrency failure");
    }

    @GetMapping("/data-integrity-violation")
    public void dataIntegrityViolation() {
        throw new DataIntegrityViolationException("test data integrity violation");
    }

    @GetMapping("/duplicate-key")
    public void duplicateKey() {
        throw new DuplicateKeyException("test duplicate key");
    }

    @GetMapping("/constraint-violation")
    public void constraintViolation(@RequestParam ConstraintKind kind, @RequestParam String sql) {
        throw new DataIntegrityViolationException(
            "test constraint violation",
            new ConstraintViolationException("test constraint violation", new SQLException("test"), sql, kind, "test_constraint")
        );
    }

    @GetMapping("/missing-property")
    public void missingProperty() {
        throw new DataIntegrityViolationException(
            "test missing property",
            new PropertyValueException("test missing property", "Test", "name")
        );
    }

    @GetMapping("/data-exception")
    public void dataException() {
        throw new DataIntegrityViolationException(
            "test data exception",
            new DataException("test value too long", new SQLException("test", "22001"), "update test")
        );
    }

    @GetMapping("/transient-reference")
    public void transientReference() {
        throw new InvalidDataAccessApiUsageException(
            "test transient reference",
            new IllegalStateException(new TransientObjectException("test transient object"))
        );
    }

    @GetMapping("/unknown-reference")
    public void unknownReference() {
        throw new ObjectRetrievalFailureException(Object.class, 1L);
    }

    @GetMapping("/unknown-lazy-reference")
    public void unknownLazyReference() {
        throw new EntityNotFoundException("test unknown reference");
    }

    @GetMapping("/unknown-reference-as-cause")
    public void unknownReferenceAsCause() {
        throw new IllegalStateException("test wrapped exception", new EntityNotFoundException("test unknown reference"));
    }

    @GetMapping("/unknown-reference-with-response-status-exception")
    public void unknownReferenceWithResponseStatusException() {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "test not found", new EntityNotFoundException("test unknown reference"));
    }

    @GetMapping("/unknown-reference-with-response-status")
    public void unknownReferenceWithResponseStatus() {
        throw (TestResponseStatusException) new TestResponseStatusException().initCause(
            new EntityNotFoundException("test unknown reference")
        );
    }

    @GetMapping("/invalid-sort")
    public void invalidSort() {
        throw new InvalidDataAccessApiUsageException("test invalid sort", new UnknownPathException("test unknown path"));
    }

    @PostMapping("/method-argument")
    public void methodArgument(@Valid @RequestBody TestDTO testDTO) {
        // empty method
    }

    @PostMapping("/method-validation/{name}")
    public void methodValidation(@PathVariable("name") @Size(max = 3) String name, @Valid @RequestBody TestDTO testDTO) {
        // empty method
    }

    @GetMapping("/missing-servlet-request-part")
    public void missingServletRequestPartException(@RequestPart("part") String part) {
        // empty method
    }

    @GetMapping("/missing-servlet-request-parameter")
    public void missingServletRequestParameterException(@RequestParam("param") String param) {
        // empty method
    }

    @GetMapping("/access-denied")
    public void accessdenied() {
        throw new AccessDeniedException("test access denied!");
    }

    @GetMapping("/unauthorized")
    public void unauthorized() {
        throw new BadCredentialsException("test authentication failed!");
    }

    @GetMapping("/authentication-data-access-failure")
    public void authenticationDataAccessFailure() {
        // The authentication provider wraps an exception of the user details service, like the database being unavailable.
        throw new InternalAuthenticationServiceException(
            "test database unavailable",
            new DataAccessResourceFailureException("test database unavailable")
        );
    }

    @GetMapping("/bad-request-alert")
    public void badRequestAlert() {
        throw new BadRequestAlertException("test bad request", "entity", "testkey");
    }

    @GetMapping("/not-found-alert")
    public void notFoundAlert() {
        throw new NotFoundAlertException("test not found", "entity", "testkey");
    }

    @GetMapping("/response-status-exception")
    public void responseStatusException() {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @GetMapping("/problem-detail")
    public void problemDetail() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The room is not free");
        problem.setTitle("Room not free");
        problem.setProperty("room", 12);
        throw new ErrorResponseException(HttpStatus.CONFLICT, problem, null);
    }

    @GetMapping("/problem-detail-without-detail")
    public void problemDetailWithoutDetail() {
        throw new ErrorResponseException(HttpStatus.CONFLICT);
    }

    @GetMapping("/binding-failure")
    public void bindingFailure(@Valid @ModelAttribute TestBinding binding) {
        // The binding fails before the method is called.
    }

    @GetMapping("/response-status")
    public void exceptionWithResponseStatus() {
        throw new TestResponseStatusException();
    }

    @GetMapping("/open-api-resource-not-found")
    public void openApiResourceNotFound() {
        throw new OpenApiResourceNotFoundException("test open api resource not found");
    }

    @GetMapping("/internal-server-error")
    public void internalServerError() {
        throw new RuntimeException();
    }

    @GetMapping("/error")
    public void error() {
        throw new AssertionError("test error");
    }

    public static class TestBinding {

        private Integer number;

        public Integer getNumber() {
            return number;
        }

        public void setNumber(Integer number) {
            this.number = number;
        }
    }

    public static class TestDTO {

        @NotNull
        private String test;

        public String getTest() {
            return test;
        }

        public void setTest(String test) {
            this.test = test;
        }
    }

    @ResponseStatus(value = HttpStatus.BAD_REQUEST, reason = "test response status")
    @SuppressWarnings("serial")
    public static class TestResponseStatusException extends RuntimeException {}
}
