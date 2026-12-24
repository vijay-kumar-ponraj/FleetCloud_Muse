package fleet.app;

import fleet.common.logging.FleetCloudLoggerStore;
import fleet.common.domain.ErrorKind;
import fleet.common.domain.FleetCloudException;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.MDC;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every exception into a Problem Details response. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    /** Every custom exception of the project arrives here. */
    @ExceptionHandler(FleetCloudException.class)
    ProblemDetail expected(FleetCloudException e) {
        HttpStatus status = switch (e.kind()) {
            case INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case CONFLICT -> HttpStatus.CONFLICT;
            case INTERNAL -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        if (ErrorKind.INTERNAL == e.kind()) {
            FleetCloudLoggerStore.REQUEST_FAILED.log(Map.of(), e);
            return problem(status, Constants.ApiExceptionHandler.UNEXPECTED);
        }
        FleetCloudLoggerStore.REQUEST_REJECTED.log(
                Map.of("kind", e.kind().name(), "reason", String.valueOf(e.getMessage())));
        return problem(status, e.getMessage());
    }

    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class})
    ProblemDetail stateConflict(Exception e) {
        FleetCloudLoggerStore.REQUEST_CONFLICT.log(Map.of(), e);
        return problem(HttpStatus.CONFLICT, Constants.ApiExceptionHandler.CONFLICT);
    }

    @ExceptionHandler(RuntimeException.class)
    ProblemDetail unexpected(RuntimeException e) {
        FleetCloudLoggerStore.REQUEST_FAILED.log(Map.of(), e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, Constants.ApiExceptionHandler.UNEXPECTED);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = e.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        error -> snakeCase(error.getField()),
                        error -> String.valueOf(error.getDefaultMessage()),
                        (first, second) -> first));
        return invalidFields(e, errors, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        // With a constraint on a path value, the errors of a request body arrive here too.
        Map<String, String> errors = e.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> Map.entry(
                                name(error, result.getMethodParameter().getParameterName()),
                                String.valueOf(error.getDefaultMessage()))))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (first, second) -> first));
        return invalidFields(e, errors, headers, status, request);
    }

    private ResponseEntity<Object> invalidFields(
            Exception e, Map<String, String> errors, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        FleetCloudLoggerStore.REQUEST_INVALID.log(
                Map.of("fields", errors.keySet().stream().sorted().collect(Collectors.joining(","))));
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, Constants.ApiExceptionHandler.INVALID_FIELDS);
        body.setProperty("errors", errors);
        return handleExceptionInternal(e, body, headers, status, request);
    }

    private static String name(MessageSourceResolvable error, String parameter) {
        return snakeCase(error instanceof FieldError field ? field.getField() : parameter);
    }

    private static String snakeCase(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
    }

    private static ProblemDetail problem(HttpStatus status, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        String requestId = MDC.get(Constants.RequestIdFilter.LOG_KEY);
        if (requestId != null) {
            problem.setProperty("request_id", requestId);
        }
        return problem;
    }
}
