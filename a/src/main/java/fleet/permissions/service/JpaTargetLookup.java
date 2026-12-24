package fleet.permissions.service;

import fleet.common.domain.ResourceRef;
import fleet.permissions.domain.Target;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.RobotRepository;
import fleet.permissions.persistence.StoreRepository;
import fleet.permissions.persistence.UserAccountRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class JpaTargetLookup implements TargetLookup {

    private final CompanyRepository companies;
    private final StoreRepository stores;
    private final RobotRepository robots;
    private final UserAccountRepository users;

    public JpaTargetLookup(
            CompanyRepository companies,
            StoreRepository stores,
            RobotRepository robots,
            UserAccountRepository users) {
        this.companies = companies;
        this.stores = stores;
        this.robots = robots;
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Target> find(ResourceRef resource) {
        String id = resource.id();
        return switch (resource.type()) {
            case COMPANY -> companies.findById(id).map(company -> Target.company(company.getId()));
            case STORE -> stores.findById(id).map(store -> Target.store(store.getCompanyId(), store.getId()));
            case ROBOT -> robots.findById(id)
                    .map(robot -> Target.robot(robot.getCompanyId(), robot.getStore().getId()));
            case USER -> users.findById(id).map(user -> Target.user(user.getCompanyId()));
        };
    }
}
