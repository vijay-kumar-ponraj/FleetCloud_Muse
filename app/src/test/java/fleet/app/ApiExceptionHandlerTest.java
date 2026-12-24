package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;

import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.InvalidRequestException;
import fleet.common.domain.NotFoundException;
import fleet.common.json.DataException;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ProblemDetail;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @AfterEach
    void clearTheRequestId() {
        MDC.clear();
    }

    static Stream<Arguments> failures() {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        Throwable cause = new IllegalStateException("secret");
        return Stream.of(
                Arguments.of(handler.expected(new NotFoundException("gone")), 404),
                Arguments.of(handler.expected(new ForbiddenException("no")), 403),
                Arguments.of(handler.expected(new ConflictException("taken")), 409),
                Arguments.of(handler.expected(new InvalidRequestException("no")), 400),
                Arguments.of(handler.expected(new DataException("secret path", cause)), 500),
                Arguments.of(handler.stateConflict(new DataIntegrityViolationException("secret sql")), 409),
                Arguments.of(handler.stateConflict(new OptimisticLockingFailureException("secret sql")), 409),
                Arguments.of(handler.unexpected(new IllegalStateException("secret sql")), 500));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void answersWithTheStatusAndNoInternalMessage(ProblemDetail problem, int status) {
        assertThat(problem.getStatus()).isEqualTo(status);
        assertThat(problem.getDetail()).doesNotContain("secret");
    }

    @Test
    void addsTheRequestIdWhenThereIsOne() {
        MDC.put("request_id", "r-1");

        assertThat(handler.expected(new ConflictException("taken")).getProperties())
                .containsEntry("request_id", "r-1");
    }
}
