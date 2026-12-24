package fleet.permissions.service;

import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.persistence.RobotRepository;
import fleet.permissions.persistence.StoreRepository;
import jakarta.persistence.EntityManager;

public class RobotService {

    public RobotService(
            RobotRepository robots,
            StoreRepository stores,
            EntityManager entityManager,
            AuthzPolicy policy,
            TenantContext context) {}

    public CursorPage<RobotResponse> list(String cursor, int limit) {
        throw new UnsupportedOperationException();
    }

    public RobotResponse get(String id) {
        throw new UnsupportedOperationException();
    }

    public RobotResponse create(CreateRobotRequest request) {
        throw new UnsupportedOperationException();
    }

    public RobotResponse update(String id, UpdateRobotRequest request) {
        throw new UnsupportedOperationException();
    }

    public void delete(String id) {
        throw new UnsupportedOperationException();
    }
}
