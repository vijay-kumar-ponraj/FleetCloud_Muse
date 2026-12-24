package fleet.common.domain;

import static org.assertj.core.api.Assertions.assertThat;

import fleet.common.cli.UsageException;
import fleet.common.json.DataException;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;

/** Lives in app, which sees every module. */
class FleetCloudExceptionTest {

    static Stream<Arguments> exceptions() {
        return Stream.of(
                Arguments.of(new NotFoundException("m"), ErrorKind.NOT_FOUND),
                Arguments.of(new ForbiddenException("m"), ErrorKind.FORBIDDEN),
                Arguments.of(new ConflictException("m"), ErrorKind.CONFLICT),
                Arguments.of(new InvalidRequestException("m"), ErrorKind.INVALID_REQUEST),
                Arguments.of(new UsageException("m"), ErrorKind.INVALID_REQUEST),
                Arguments.of(new DataException("m", new IllegalStateException()), ErrorKind.INTERNAL));
    }

    @ParameterizedTest
    @MethodSource("exceptions")
    void tellsWhatKindOfFailureItIs(FleetCloudException exception, ErrorKind kind) {
        assertThat(exception.kind()).isEqualTo(kind);
        assertThat(exception).hasMessage("m").isInstanceOf(RuntimeException.class);
    }

    @Test
    void isTheBaseOfEveryCustomException() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(Throwable.class));

        assertThat(scanner.findCandidateComponents("fleet"))
                .isNotEmpty()
                .allSatisfy(found -> assertThat(FleetCloudException.class)
                        .isAssignableFrom(Class.forName(found.getBeanClassName())));
    }
}
