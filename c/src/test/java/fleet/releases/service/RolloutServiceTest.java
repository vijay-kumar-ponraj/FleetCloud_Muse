package fleet.releases.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fleet.common.domain.Caller;
import fleet.common.domain.NotFoundException;
import fleet.releases.persistence.Release;
import fleet.releases.persistence.ReleaseRepository;
import fleet.releases.persistence.RobotReleaseRepository;
import fleet.releases.persistence.Rollout;
import fleet.releases.persistence.RolloutMemberRepository;
import fleet.releases.persistence.RolloutRepository;
import fleet.releases.persistence.StoredFileRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The service refuses on its own, without help from row-level security. */
class RolloutServiceTest {

    private final ReleaseRepository releases = mock(ReleaseRepository.class);
    private final RolloutRepository rollouts = mock(RolloutRepository.class);
    private final Caller notAnAdmin = () -> false;

    @Test
    void hidesAnExistingRolloutFromSomeoneWhoIsNotAnAdmin() {
        when(rollouts.findById(1L)).thenReturn(Optional.of(new Rollout("r-1", Instant.EPOCH)));
        RolloutService service = new RolloutService(
                releases,
                mock(StoredFileRepository.class),
                mock(RobotReleaseRepository.class),
                rollouts,
                mock(RolloutMemberRepository.class),
                mock(EntityManager.class),
                notAnAdmin,
                Clock.systemUTC());

        assertThatThrownBy(() -> service.get(1)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void hidesAnExistingReleaseFromSomeoneWhoIsNotAnAdmin() {
        when(releases.findById("r-1")).thenReturn(Optional.of(new Release("r-1", 1)));
        ReleaseRegistry registry = new ReleaseRegistry(
                releases, mock(RobotReleaseRepository.class), mock(EntityManager.class), notAnAdmin);

        assertThatThrownBy(() -> registry.get("r-1")).isInstanceOf(NotFoundException.class);
    }
}
