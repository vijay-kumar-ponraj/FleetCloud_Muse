package fleet.permissions.service;

import java.util.Map;
import fleet.common.logging.FleetCloudLoggerStore;
import fleet.common.domain.Action;
import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.InvalidRequestException;
import fleet.common.domain.NotFoundException;
import fleet.common.persistence.Robot;
import fleet.common.persistence.Store;
import fleet.permissions.Constants;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Target;
import fleet.permissions.persistence.RobotRepository;
import fleet.permissions.persistence.Specifications;
import fleet.permissions.persistence.StoreRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RobotService {

    private final RobotRepository robots;
    private final StoreRepository stores;
    private final EntityManager entityManager;
    private final AuthzPolicy policy;
    private final TenantContext context;

    public RobotService(
            RobotRepository robots,
            StoreRepository stores,
            EntityManager entityManager,
            AuthzPolicy policy,
            TenantContext context) {
        this.robots = robots;
        this.stores = stores;
        this.entityManager = entityManager;
        this.policy = policy;
        this.context = context;
    }

    @Transactional(readOnly = true)
    public CursorPage<RobotResponse> list(String cursor, int limit) {
        return Pages.read(
                "robots",
                robots,
                Specifications.robots(policy.storeScope(context.require())),
                cursor,
                limit,
                Robot::getId,
                RobotService::response);
    }

    @Transactional(readOnly = true)
    public RobotResponse get(String id) {
        return response(readable(id));
    }

    @Transactional
    public RobotResponse create(CreateRobotRequest request) {
        Store store = readableStore(request.storeId());
        requireWrite(Target.robot(store.getCompanyId(), store.getId()));
        if (robots.existsById(request.id())) {
            throw new ConflictException(Constants.ID_TAKEN);
        }
        Robot robot = new Robot(request.id(), store, request.serial());
        entityManager.persist(robot);
        FleetCloudLoggerStore.ROBOT_CREATED.logAfterCommit(Map.of("robot_id", robot.getId(), "store_id", request.storeId()));
        return response(robot);
    }

    @Transactional
    public RobotResponse update(String id, UpdateRobotRequest request) {
        Robot robot = readable(id);
        requireWrite(target(robot));
        if (request.storeId() != null) {
            Store destination = readableStore(request.storeId());
            if (!destination.getCompanyId().equals(robot.getCompanyId())) {
                throw new InvalidRequestException("A robot cannot move to another company");
            }
            requireWrite(Target.robot(destination.getCompanyId(), destination.getId()));
            robot.moveTo(destination);
        }
        if (request.serial() != null) {
            robot.changeSerial(request.serial());
        }
        FleetCloudLoggerStore.ROBOT_UPDATED.logAfterCommit(Map.of("robot_id", id, "store_id", robot.getStore().getId()));
        return response(robot);
    }

    @Transactional
    public void delete(String id) {
        Robot robot = readable(id);
        requireWrite(target(robot));
        robots.delete(robot);
        FleetCloudLoggerStore.ROBOT_DELETED.logAfterCommit(Map.of("robot_id", id));
    }

    private Robot readable(String id) {
        return robots.findById(id)
                .filter(robot -> policy.allows(context.require(), Action.READ, target(robot)))
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
    }

    private Store readableStore(String id) {
        return stores.findById(id)
                .filter(store -> policy.allows(
                        context.require(), Action.READ, Target.store(store.getCompanyId(), store.getId())))
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
    }

    private void requireWrite(Target target) {
        if (!policy.allows(context.require(), Action.WRITE, target)) {
            throw new ForbiddenException(Constants.NOT_ALLOWED);
        }
    }

    private static Target target(Robot robot) {
        return Target.robot(robot.getCompanyId(), robot.getStore().getId());
    }

    private static RobotResponse response(Robot robot) {
        return new RobotResponse(
                robot.getId(), robot.getCompanyId(), robot.getStore().getId(), robot.getSerial());
    }
}
