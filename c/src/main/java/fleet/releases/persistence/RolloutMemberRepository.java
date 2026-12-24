package fleet.releases.persistence;

import fleet.releases.domain.RobotStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RolloutMemberRepository extends JpaRepository<RolloutMember, MemberId> {

    @Query("""
            select m from RolloutMember m
            where m.id.rolloutId = :rolloutId and m.id.robotId > :after
            order by m.id.robotId""")
    List<RolloutMember> findPage(long rolloutId, String after, Limit limit);

    @Query("""
            select new fleet.releases.persistence.WaveCount(m.wave, m.status, count(m))
            from RolloutMember m where m.id.rolloutId = :rolloutId
            group by m.wave, m.status
            order by m.wave""")
    List<WaveCount> countByWave(long rolloutId);

    /**
     * The robot whose turn it is in the store of the given robot: the first one of that store, by id,
     * that has not reported in the wave.
     */
    @Query("""
            select min(m.id.robotId) from RolloutMember m join Robot r on r.id = m.id.robotId
            where m.id.rolloutId = :rolloutId and m.wave = :wave and m.status = :status
              and r.store.id = (select o.store.id from Robot o where o.id = :robotId)""")
    Optional<String> firstInStore(long rolloutId, int wave, RobotStatus status, String robotId);

    @Query("select min(m.wave) from RolloutMember m where m.id.rolloutId = :rolloutId and m.status = :status")
    Optional<Integer> firstWaveWith(long rolloutId, RobotStatus status);
}
