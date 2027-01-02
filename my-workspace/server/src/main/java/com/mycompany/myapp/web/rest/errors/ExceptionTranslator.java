package com.mycompany.myapp.web.rest.errors;

import static org.springframework.core.annotation.AnnotatedElementUtils.findMergedAnnotation;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.PropertyValueException;
import org.hibernate.TransientObjectException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.hibernate.exception.DataException;
import org.hibernate.query.sqm.UnknownPathException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.api.OpenApiResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.env.Environment;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.orm.ObjectRetrievalFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.transaction.TransactionException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.ErrorResponse;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tech.jhipster.config.JHipsterConstants;
import tech.jhipster.web.rest.errors.ProblemDetailWithCause;
import tech.jhipster.web.rest.errors.ProblemDetailWithCause.ProblemDetailWithCauseBuilder;
import tech.jhipster.web.util.HeaderUtil;

/**
 * Controller advice to translate the server side exceptions to client-friendly JSON structures.
 * The error response follows <a href="https://tools.ietf.org/html/rfc7807">RFC7807 - Problem Details for HTTP APIs</a>.
 */
@ControllerAdvice
public class ExceptionTranslator extends ResponseEntityExceptionHandler {

    private static final String FIELD_ERRORS_KEY = "fieldErrors";
    private static final String MESSAGE_KEY = "message";
    private static final String PATH_KEY = "path";
    private static final boolean CAUSAL_CHAIN_ENABLED = false;
    /**
     * A package or a class name in a message: a name under a well-known root or the package of the application, like
     * "org.jhipster.blog.service", that does not start inside a hostname, an email address or a path, so that
     * "example.com.au" or "user@org.example" are kept; or a qualified class name, like "de.acme.myModule.Service".
     */
    private static final Pattern PACKAGE_NAME = Pattern.compile(
        "(?<![\\w$.@/-])(?:(?:java|javax|jakarta|org|com|net|io)\\.[A-Za-z_$]|" +
            Pattern.quote("com.mycompany.myapp") +
            "\\b)|\\b[a-z_][\\w$]*+(?:\\.[a-z_][\\w$]*+)*+\\.[A-Z]"
    );

    /** A delete statement, after the comment Hibernate can start a statement with. */
    private static final Pattern DELETE_STATEMENT = Pattern.compile(
        "^\\s*(?:/\\*.*?\\*/\\s*)?delete\\b",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Logger LOG = LoggerFactory.getLogger(ExceptionTranslator.class);

    @Value("${jhipster.clientApp.name:jhipster}")
    private String applicationName;

    private final Environment env;

    public ExceptionTranslator(Environment env) {
        this.env = env;
    }

    @ExceptionHandler
    public ResponseEntity<Object> handleAnyException(Throwable ex, NativeWebRequest request) {
        LOG.debug("Converting Exception to Problem Details:", ex);
        ProblemDetailWithCause pdCause = wrapAndCustomizeProblem(ex, request);
        // An Error, like the one of an assertion, is not an Exception: it is wrapped to be handled as one
        Exception exception = ex instanceof Exception e ? e : new IllegalStateException(ex);
        return handleExceptionInternal(exception, pdCause, buildHeaders(ex), HttpStatusCode.valueOf(pdCause.getStatus()), request);
    }

    @SuppressWarnings("java:S2638")
    @Nullable
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
        Exception ex,
        @Nullable Object body,
        HttpHeaders headers,
        HttpStatusCode statusCode,
        WebRequest request
    ) {
        if (!(body instanceof ProblemDetailWithCause)) {
            ProblemDetailWithCause problem = getProblemDetailWithCause(ex);
            problem.setStatus(statusCode.value());
            if (body instanceof ProblemDetail problemDetail) problem.setDetail(problemDetail.getDetail());
            body = customizeProblem(problem, ex, (NativeWebRequest) request);
        }
        HttpHeaders alertHeaders = buildHeaders(ex);
        if (alertHeaders != null) {
            alertHeaders.putAll(headers);
            headers = alertHeaders;
        }
        if (statusCode.is5xxServerError()) {
            // Spring does not log an exception handled here: a server error would not show in the logs above debug
            LOG.error("Answering with the server error {}", statusCode.value(), ex);
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    protected ProblemDetailWithCause wrapAndCustomizeProblem(Throwable ex, NativeWebRequest request) {
        return customizeProblem(getProblemDetailWithCause(ex), ex, request);
    }

    private ProblemDetailWithCause getProblemDetailWithCause(Throwable ex) {
        if (isAuthenticationServiceFailure(ex)) {
            // The cause, like a failure of the database, is not told to the client
            return ProblemDetailWithCauseBuilder.instance()
                .withStatus(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .withDetail("Authentication is unavailable")
                .build();
        }
        if (
            ex instanceof ErrorResponseException exp && exp.getBody() instanceof ProblemDetailWithCause problemDetailWithCause
        ) return problemDetailWithCause;
        ProblemDetailWithCause problem = ProblemDetailWithCauseBuilder.instance().withStatus(toStatus(ex).value()).build();
        ProblemDetail source = getProblemDetail(ex);
        if (source != null) {
            problem.setType(source.getType());
            problem.setDetail(source.getDetail());
            problem.setInstance(source.getInstance());
            Map<String, Object> properties = source.getProperties();
            if (properties != null) properties.forEach(problem::setProperty);
        }
        return problem;
    }

    /**
     * The problem detail an exception was created with, by a service for example. A ResponseStatusException has a reason
     * instead, and the exceptions of this package have a problem of their own.
     */
    private @Nullable ProblemDetail getProblemDetail(Throwable err) {
        if (!(err instanceof ErrorResponseException exp) || err instanceof ResponseStatusException) return null;
        return exp.getBody() instanceof ProblemDetailWithCause ? null : exp.getBody();
    }

    protected ProblemDetailWithCause customizeProblem(ProblemDetailWithCause problem, Throwable err, NativeWebRequest request) {
        if (problem.getStatus() <= 0) problem.setStatus(toStatus(err));

        if (problem.getType() == null || problem.getType().equals(URI.create("about:blank"))) problem.setType(getMappedType(err));

        // higher precedence to Custom/ResponseStatus types
        String title = extractTitle(err, problem.getStatus());
        String problemTitle = problem.getTitle();
        if (problemTitle == null || !problemTitle.equals(title)) {
            problem.setTitle(title);
        }

        problem.setDetail(getCustomizedErrorDetails(err, problem.getDetail()));

        Map<String, Object> problemProperties = problem.getProperties();
        if (problemProperties == null || !problemProperties.containsKey(MESSAGE_KEY)) problem.setProperty(
            MESSAGE_KEY,
            getMappedMessageKey(err) != null ? getMappedMessageKey(err) : "error.http." + problem.getStatus()
        );

        if (problemProperties == null || !problemProperties.containsKey(PATH_KEY)) problem.setProperty(PATH_KEY, getPathValue(request));

        setFieldErrors(problem, err, problemProperties);

        problem.setCause(buildCause(err.getCause(), request).orElse(null));

        return problem;
    }

    private void setFieldErrors(ProblemDetailWithCause problem, Throwable err, Map<String, Object> problemProperties) {
        if (problemProperties != null && problemProperties.containsKey(FIELD_ERRORS_KEY)) return;

        if (err instanceof MethodArgumentNotValidException fieldException) {
            problem.setProperty(FIELD_ERRORS_KEY, getFieldErrors(fieldException));
        } else if (err instanceof HandlerMethodValidationException methodValidationException) {
            problem.setProperty(FIELD_ERRORS_KEY, getFieldErrors(methodValidationException));
        } else if (err instanceof ConstraintViolationException constraintViolationException) {
            problem.setProperty(FIELD_ERRORS_KEY, getFieldErrors(constraintViolationException));
        } else if (getNullProperty(err) instanceof PropertyValueException nullProperty) {
            problem.setProperty(FIELD_ERRORS_KEY, List.of(getFieldError(nullProperty)));
        }
    }

    /** The required property Hibernate found empty, as the field error a missing {@code @NotNull} would have given. */
    private FieldErrorVM getFieldError(PropertyValueException nullProperty) {
        String entityName = nullProperty.getEntityName();
        return new FieldErrorVM(
            objectName(entityName.substring(entityName.lastIndexOf('.') + 1)),
            nullProperty.getPropertyName(),
            "must not be null",
            "NotNull"
        );
    }

    private String extractTitle(Throwable err, int statusCode) {
        return getCustomizedTitle(err) != null ? getCustomizedTitle(err) : extractTitleForResponseStatus(err, statusCode);
    }

    private List<FieldErrorVM> getFieldErrors(MethodArgumentNotValidException ex) {
        return ex.getBindingResult().getFieldErrors().stream().map(this::toFieldError).toList();
    }

    /**
     * The errors of a method validated as a whole, which a constraint on one of its parameters asks for: the ones of
     * the fields of a validated argument, like the request body, and the ones of the other parameters, by their name.
     */
    private List<FieldErrorVM> getFieldErrors(HandlerMethodValidationException ex) {
        return ex
            .getParameterValidationResults()
            .stream()
            .flatMap(result ->
                result instanceof ParameterErrors errors
                    ? errors.getFieldErrors().stream().map(this::toFieldError)
                    : result
                          .getResolvableErrors()
                          .stream()
                          .map(error ->
                              new FieldErrorVM(
                                  objectName(result.getMethodParameter().getContainingClass().getSimpleName()),
                                  result.getMethodParameter().getParameterName(),
                                  error.getDefaultMessage(),
                                  getCode(error)
                              )
                          )
            )
            .toList();
    }

    /**
     * The name of the object of a field error, the prefix of the translation keys of its fields: an entity without the
     * suffix of its DTO.
     */
    static String objectName(String name) {
        String objectName = StringUtils.uncapitalize(name);
        return objectName.replaceFirst("DTO$", "");
    }

    private FieldErrorVM toFieldError(FieldError f) {
        return new FieldErrorVM(
            objectName(f.getObjectName()),
            f.getField(),
            f.isBindingFailure() || StringUtils.isBlank(f.getDefaultMessage()) ? f.getCode() : f.getDefaultMessage(),
            f.getCode()
        );
    }

    private String getCode(MessageSourceResolvable error) {
        String[] codes = error.getCodes();
        return codes == null || codes.length == 0 ? null : codes[codes.length - 1];
    }

    private List<FieldErrorVM> getFieldErrors(ConstraintViolationException ex) {
        return ex
            .getConstraintViolations()
            .stream()
            .map(violation ->
                new FieldErrorVM(
                    objectName(violation.getRootBeanClass().getSimpleName()),
                    violation.getPropertyPath().toString(),
                    violation.getMessage(),
                    violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName()
                )
            )
            .toList();
    }

    private String extractTitleForResponseStatus(Throwable err, int statusCode) {
        var specialStatus = extractResponseStatus(err);
        return specialStatus == null ? HttpStatus.valueOf(statusCode).getReasonPhrase() : specialStatus.reason();
    }

    private String extractURI(NativeWebRequest request) {
        HttpServletRequest nativeRequest = request.getNativeRequest(HttpServletRequest.class);
        return nativeRequest != null ? nativeRequest.getRequestURI() : StringUtils.EMPTY;
    }

    private HttpStatus toStatus(final Throwable throwable) {
        // Let the ErrorResponse take this responsibility
        if (throwable instanceof ErrorResponse err) return HttpStatus.valueOf(err.getBody().getStatus());

        return Optional.ofNullable(getMappedStatus(throwable)).orElse(
            Optional.ofNullable(resolveResponseStatus(throwable)).map(ResponseStatus::value).orElse(HttpStatus.INTERNAL_SERVER_ERROR)
        );
    }

    private ResponseStatus extractResponseStatus(final Throwable throwable) {
        return resolveResponseStatus(throwable);
    }

    private ResponseStatus resolveResponseStatus(final Throwable type) {
        final ResponseStatus candidate = findMergedAnnotation(type.getClass(), ResponseStatus.class);
        return candidate == null && type.getCause() != null ? resolveResponseStatus(type.getCause()) : candidate;
    }

    private URI getMappedType(Throwable err) {
        if (isValidationFailure(err) || isNullProperty(err)) return ErrorConstants.CONSTRAINT_VIOLATION_TYPE;
        return ErrorConstants.DEFAULT_TYPE;
    }

    private String getMappedMessageKey(Throwable err) {
        if (isValidationFailure(err) || isNullProperty(err)) {
            return ErrorConstants.ERR_VALIDATION;
        } else if (err instanceof ConcurrencyFailureException || err.getCause() instanceof ConcurrencyFailureException) {
            return ErrorConstants.ERR_CONCURRENCY_FAILURE;
        } else if (isDataIntegrityViolation(err)) {
            return getDataIntegrityViolationMessageKey(err);
        }
        return null;
    }

    private String getCustomizedTitle(Throwable err) {
        if (isValidationFailure(err)) return "Method argument not valid";
        ProblemDetail problemDetail = getProblemDetail(err);
        return problemDetail == null ? null : problemDetail.getTitle();
    }

    private boolean isValidationFailure(Throwable err) {
        return (
            err instanceof MethodArgumentNotValidException ||
            err instanceof HandlerMethodValidationException ||
            err instanceof ConstraintViolationException
        );
    }

    private String getCustomizedErrorDetails(Throwable err, String currentDetail) {
        // Where we disagree with Spring defaults
        if (err instanceof NoResourceFoundException) return HttpStatus.NOT_FOUND.getReasonPhrase();
        if (currentDetail != null) return currentDetail;

        // The message of such an exception starts with the code and the name of its status
        if (err instanceof ResponseStatusException exp) return getReasonOrStatus(exp);
        // The message of such an exception is its whole body, the message key of the problem tells the error
        if (err instanceof ErrorResponseException) return null;

        Collection<String> activeProfiles = List.of(env.getActiveProfiles());
        if (activeProfiles.contains(JHipsterConstants.SPRING_PROFILE_PRODUCTION)) {
            String productionDetail = getProductionErrorDetails(err);
            if (productionDetail != null) return productionDetail;
        }
        // higher precedence to cause
        String detail = err.getCause() != null ? err.getCause().getMessage() : err.getMessage();
        return activeProfiles.contains(JHipsterConstants.SPRING_PROFILE_PRODUCTION) && containsPackageName(detail)
            ? "Unexpected runtime exception"
            : detail;
    }

    private String getProductionErrorDetails(Throwable err) {
        // The message of an Error, like a class not found, can tell the internals of the application.
        // A servlet application gets the Error as the cause of the ServletException of the DispatcherServlet.
        if (err instanceof Error || err.getCause() instanceof Error) return "Unexpected runtime exception";
        if (err instanceof HttpMessageConversionException) return "Unable to convert http message";
        if (isInvalidSortProperty(err)) return "Invalid sort property";
        if (isDataIntegrityViolation(err)) return "Data integrity violation";
        if (err instanceof DataAccessException) return "Failure during data access";
        // A transaction that can't start, for example with the database down, has a cause whose message comes from the JDBC driver or connection pool.
        if (err instanceof TransactionException) return "Failure during data access";
        return null;
    }

    private HttpStatus getMappedStatus(Throwable err) {
        // Where we disagree with Spring defaults
        if (err instanceof AccessDeniedException) return HttpStatus.FORBIDDEN;
        if (err instanceof ConcurrencyFailureException) return HttpStatus.CONFLICT;
        if (isAuthenticationServiceFailure(err)) return HttpStatus.INTERNAL_SERVER_ERROR;
        if (err instanceof AuthenticationException) return HttpStatus.UNAUTHORIZED;
        if (err instanceof ConstraintViolationException) return HttpStatus.BAD_REQUEST;
        if (err instanceof OpenApiResourceNotFoundException) return HttpStatus.NOT_FOUND;
        if (isInvalidSortProperty(err)) return HttpStatus.BAD_REQUEST;
        if (isDataIntegrityViolation(err)) return getDataIntegrityViolationStatus(err);
        return null;
    }

    private String getReasonOrStatus(ResponseStatusException err) {
        return err.getReason() != null ? err.getReason() : HttpStatus.valueOf(err.getStatusCode().value()).getReasonPhrase();
    }

    private URI getPathValue(NativeWebRequest request) {
        if (request == null) return URI.create("about:blank");
        return URI.create(extractURI(request));
    }

    private HttpHeaders buildHeaders(Throwable err) {
        if (err instanceof BadRequestAlertException badRequestAlertException) {
            return HeaderUtil.createFailureAlert(
                applicationName,
                true,
                badRequestAlertException.getEntityName(),
                badRequestAlertException.getErrorKey(),
                badRequestAlertException.getMessage()
            );
        }
        if (err instanceof NotFoundAlertException notFoundAlertException) {
            return HeaderUtil.createFailureAlert(
                applicationName,
                true,
                notFoundAlertException.getEntityName(),
                notFoundAlertException.getErrorKey(),
                notFoundAlertException.getMessage()
            );
        }
        return null;
    }

    public Optional<ProblemDetailWithCause> buildCause(final Throwable throwable, NativeWebRequest request) {
        if (throwable != null && isCausalChainEnabled()) {
            return Optional.of(customizeProblem(getProblemDetailWithCause(throwable), throwable, request));
        }
        return Optional.empty();
    }

    protected boolean isCausalChainEnabled() {
        // Customize as per the needs
        return CAUSAL_CHAIN_ENABLED;
    }

    private boolean isInvalidSortProperty(Throwable err) {
        // A query with its own select fails when it runs instead of when the sort is read.
        for (Throwable cause = err; cause != null; cause = cause.getCause()) {
            if (cause instanceof UnknownPathException) return true;
        }
        return err instanceof PropertyReferenceException;
    }

    private boolean isDataIntegrityViolation(Throwable err) {
        // A reference to an entity without id fails before a statement is sent to the database, and one to an unknown entity
        // may fail when it is loaded after the repository, by the mapper of a DTO for example.
        // An exception with a status of its own keeps it, whatever its cause.
        boolean hasStatus = err instanceof ErrorResponse || resolveResponseStatus(err) != null;
        for (Throwable cause = hasStatus ? null : err; cause != null; cause = cause.getCause()) {
            if (cause instanceof TransientObjectException || cause instanceof EntityNotFoundException) return true;
        }
        // A reference to an unknown entity may fail when the repository loads the referenced entity.
        if (err instanceof ObjectRetrievalFailureException) return true;
        return err instanceof DataIntegrityViolationException;
    }

    /**
     * The status of a data integrity violation: a conflict with the data of the database, a duplicate key or the delete of
     * a record another one references (409), a value the database cannot hold, which a validation of the application
     * should have refused (500), else an error in the data of the request (400).
     */
    private HttpStatus getDataIntegrityViolationStatus(Throwable err) {
        for (Throwable cause = err; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                // The delete of an entity another one still references; any other violation is in the data of the request.
                return violation.getKind() == ConstraintKind.UNIQUE ||
                    (violation.getKind() == ConstraintKind.FOREIGN_KEY && isDelete(violation.getSQL()))
                    ? HttpStatus.CONFLICT
                    : HttpStatus.BAD_REQUEST;
            }
            // A data exception (class 22 of the SQL states), like a value too long: not a violation of a constraint but a
            // validation the application misses.
            if (cause instanceof DataException) return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return err instanceof DuplicateKeyException ? HttpStatus.CONFLICT : HttpStatus.BAD_REQUEST;
    }

    /**
     * The message of a data integrity violation: its own for a value another record already has and for the delete of a
     * record another one references; the one of a data integrity violation for any other one, and when the database does
     * not tell which constraint is violated.
     */
    private String getDataIntegrityViolationMessageKey(Throwable err) {
        for (Throwable cause = err; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                if (violation.getKind() == ConstraintKind.UNIQUE) return ErrorConstants.ERR_DUPLICATE_VALUE;
                if (violation.getKind() == ConstraintKind.FOREIGN_KEY && isDelete(violation.getSQL())) {
                    return ErrorConstants.ERR_RECORD_IN_USE;
                }
                return ErrorConstants.ERR_DATA_INTEGRITY_VIOLATION;
            }
        }
        return err instanceof DuplicateKeyException ? ErrorConstants.ERR_DUPLICATE_VALUE : ErrorConstants.ERR_DATA_INTEGRITY_VIOLATION;
    }

    private boolean isDelete(@Nullable String sql) {
        return sql != null && DELETE_STATEMENT.matcher(sql).find();
    }

    private boolean isNullProperty(Throwable err) {
        return getNullProperty(err) != null;
    }

    /** A required property Hibernate found empty before sending the statement: a validation the request failed. */
    private @Nullable PropertyValueException getNullProperty(Throwable err) {
        for (Throwable cause = err; cause != null; cause = cause.getCause()) {
            if (cause instanceof PropertyValueException nullProperty) return nullProperty;
        }
        return null;
    }

    /**
     * An authentication that failed for another reason than the credentials or the state of the user: the authentication
     * provider wraps the exceptions of the user details service, the ones of an outage of the database as well as a user
     * not activated.
     */
    private boolean isAuthenticationServiceFailure(Throwable err) {
        return err instanceof InternalAuthenticationServiceException && !(err.getCause() instanceof AuthenticationException);
    }

    private boolean containsPackageName(String message) {
        return message != null && PACKAGE_NAME.matcher(message).find();
    }
}
