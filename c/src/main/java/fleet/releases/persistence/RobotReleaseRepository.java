package fleet.releases.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RobotReleaseRepository extends JpaRepository<RobotRelease, String> {

    @Query("""
            select new fleet.releases.persistence.Candidate(
                s.robotId, r.store.id, s.companyId, s.timeZone, s.releaseId)
            from RobotRelease s join Robot r on r.id = s.robotId
            where s.releaseId <> :target
            order by s.robotId""")
    List<Candidate> findWithout(String target);
}
