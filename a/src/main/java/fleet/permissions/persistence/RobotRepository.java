package fleet.permissions.persistence;

import fleet.common.persistence.Robot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RobotRepository extends JpaRepository<Robot, String>, JpaSpecificationExecutor<Robot> {}
