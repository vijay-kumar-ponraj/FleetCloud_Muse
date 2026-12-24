package fleet.permissions.service;

import fleet.common.persistence.Robot;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Principal;
import fleet.permissions.persistence.RobotRepository;
import fleet.permissions.persistence.Specifications;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class JpaVisibilityService implements VisibilityService {

    private final PrincipalService principals;
    private final RobotRepository robots;
    private final AuthzPolicy policy;
    private final TenantContext context;
    private final TransactionTemplate transaction;

    public JpaVisibilityService(
            PrincipalService principals,
            RobotRepository robots,
            AuthzPolicy policy,
            TenantContext context,
            PlatformTransactionManager transactionManager) {
        this.principals = principals;
        this.robots = robots;
        this.policy = policy;
        this.context = context;
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setReadOnly(true);
    }

    @Override
    public List<String> visibleRobotIds(String userId) {
        // The transaction has to start after the person is bound, so that it takes their scope.
        return principals.find(userId)
                .map(person -> context.callAs(person, () -> transaction.execute(status -> idsFor(person))))
                .orElseGet(List::of);
    }

    private List<String> idsFor(Principal person) {
        return robots.findAll(Specifications.robots(policy.storeScope(person)), Sort.by("id")).stream()
                .map(Robot::getId)
                .toList();
    }
}
