package fleet.releases.persistence;

import fleet.releases.domain.RolloutStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface RolloutRepository extends JpaRepository<Rollout, Long> {

    boolean existsByStatus(RolloutStatus status);

    /** Locks the rollout, so that two reports cannot both miss the stop rule. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Rollout r where r.id = :id")
    Optional<Rollout> findForUpdate(long id);
}
