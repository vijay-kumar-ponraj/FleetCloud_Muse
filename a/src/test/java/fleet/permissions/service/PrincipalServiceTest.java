package fleet.permissions.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fleet.permissions.People;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class PrincipalServiceTest {

    private final PrincipalSource source = mock(PrincipalSource.class);
    private final AtomicLong nanos = new AtomicLong();
    private final PrincipalService service = new PrincipalService(source, nanos::get);

    @Test
    void remembersAPersonForThirtySecondsAfterLoading() {
        when(source.find("u-1")).thenReturn(Optional.of(People.admin()));

        service.find("u-1");
        advance(Duration.ofSeconds(29));
        service.find("u-1");

        verify(source, times(1)).find("u-1");
    }

    @Test
    void loadsAgainAfterThirtySecondsEvenWhenUsedOften() {
        when(source.find("u-1")).thenReturn(Optional.of(People.admin()), Optional.empty());

        service.find("u-1");
        advance(Duration.ofSeconds(20));
        service.find("u-1");
        advance(Duration.ofSeconds(11));

        assertThat(service.find("u-1")).isEmpty();
    }

    @Test
    void forgetsAPersonOnRequest() {
        when(source.find("u-1")).thenReturn(Optional.of(People.admin()));

        service.find("u-1");
        service.forget("u-1");
        service.find("u-1");

        verify(source, times(2)).find("u-1");
    }

    @Test
    void forgetsEveryoneWhenTheDataIsReplaced() {
        when(source.find("u-1")).thenReturn(Optional.of(People.admin()));

        service.find("u-1");
        service.forgetAll();
        service.find("u-1");

        verify(source, times(2)).find("u-1");
    }

    private void advance(Duration time) {
        nanos.addAndGet(time.toNanos());
    }
}
