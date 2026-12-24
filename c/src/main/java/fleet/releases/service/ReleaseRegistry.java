package fleet.releases.service;

import java.util.Map;
import fleet.common.logging.FleetCloudLoggerStore;
import fleet.common.domain.Caller;
import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.InvalidRequestException;
import fleet.common.domain.NotFoundException;
import fleet.common.persistence.Robot;
import fleet.releases.Constants;
import fleet.releases.persistence.Release;
import fleet.releases.persistence.ReleaseFileId;
import fleet.releases.persistence.ReleaseRepository;
import fleet.releases.persistence.RobotRelease;
import fleet.releases.persistence.RobotReleaseRepository;
import fleet.releases.persistence.StoredFile;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records the releases that exist, and which one each robot holds. Admins only. */
@Service
public class ReleaseRegistry {

    private final ReleaseRepository releases;
    private final RobotReleaseRepository states;
    private final EntityManager entityManager;
    private final Caller caller;

    public ReleaseRegistry(
            ReleaseRepository releases,
            RobotReleaseRepository states,
            EntityManager entityManager,
            Caller caller) {
        this.releases = releases;
        this.states = states;
        this.entityManager = entityManager;
        this.caller = caller;
    }

    @Transactional
    public ReleaseResponse create(CreateReleaseRequest request) {
        if (!caller.isAdmin()) {
            throw new ForbiddenException(Constants.NOT_ALLOWED);
        }
        if (releases.existsById(request.id())) {
            throw new ConflictException(Constants.ReleaseRegistry.ID_TAKEN);
        }
        if (request.files().stream().map(FileRequest::path).distinct().count() < request.files().size()) {
            throw new InvalidRequestException(Constants.ReleaseRegistry.REPEATED_PATH);
        }
        entityManager.persist(new Release(request.id(), request.files().size()));
        FleetCloudLoggerStore.RELEASE_CREATED.logAfterCommit(Map.of("release_id", request.id(), "files", String.valueOf(request.files().size())));
        int pending = 0;
        for (FileRequest file : request.files()) {
            entityManager.persist(
                    new StoredFile(new ReleaseFileId(request.id(), file.path()), file.size(), file.sha256()));
            if (++pending % Constants.ReleaseRegistry.BATCH_SIZE == 0) {
                entityManager.flush();
                entityManager.clear();
            }
        }
        return new ReleaseResponse(request.id(), request.files().size());
    }

    @Transactional(readOnly = true)
    public ReleaseResponse get(String id) {
        return releases.findById(id)
                .filter(release -> caller.isAdmin())
                .map(release -> new ReleaseResponse(release.getId(), release.getFileCount()))
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
    }

    @Transactional
    public void setReleaseState(String robotId, ReleaseStateRequest request) {
        Robot robot = entityManager.find(Robot.class, robotId);
        if (!caller.isAdmin() || robot == null || !releases.existsById(request.releaseId())) {
            throw new NotFoundException(Constants.NO_SUCH_RECORD);
        }
        FleetCloudLoggerStore.RELEASE_STATE_SET.logAfterCommit(Map.of("robot_id", robotId, "release_id", request.releaseId()));
        states.findById(robotId)
                .ifPresentOrElse(
                        state -> state.change(request.timeZone(), request.releaseId()),
                        () -> entityManager.persist(new RobotRelease(
                                robotId, robot.getCompanyId(), request.timeZone(), request.releaseId())));
    }
}
