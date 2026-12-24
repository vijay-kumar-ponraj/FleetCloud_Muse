package fleet.releases.persistence;

import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StoredFileRepository extends JpaRepository<StoredFile, ReleaseFileId> {

    List<StoredFile> findByIdReleaseId(String releaseId);

    /** The files of the wanted release whose content is not in the held one, after a path, in path order. */
    @Query("""
            select f from StoredFile f
            where f.id.releaseId = :wanted and f.id.path > :after
              and f.sha256 not in (select h.sha256 from StoredFile h where h.id.releaseId = :held)
            order by f.id.path""")
    List<StoredFile> findMissing(String wanted, String held, String after, Limit limit);
}
