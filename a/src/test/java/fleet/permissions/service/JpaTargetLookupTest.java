package fleet.permissions.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fleet.common.domain.ResourceRef;
import fleet.common.domain.ResourceType;
import fleet.common.persistence.Company;
import fleet.common.persistence.Robot;
import fleet.common.persistence.Store;
import fleet.permissions.domain.Role;
import fleet.permissions.domain.Target;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.RobotRepository;
import fleet.permissions.persistence.StoreRepository;
import fleet.permissions.persistence.UserAccount;
import fleet.permissions.persistence.UserAccountRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class JpaTargetLookupTest {

    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final StoreRepository stores = mock(StoreRepository.class);
    private final RobotRepository robots = mock(RobotRepository.class);
    private final UserAccountRepository users = mock(UserAccountRepository.class);
    private final JpaTargetLookup lookup = new JpaTargetLookup(companies, stores, robots, users);

    @Test
    void describesEachKindOfRecord() {
        Company company = new Company("co-1", "One");
        Store store = new Store("st-1", company, "North");
        when(companies.findById("co-1")).thenReturn(Optional.of(company));
        when(stores.findById("st-1")).thenReturn(Optional.of(store));
        when(robots.findById("rb-1")).thenReturn(Optional.of(new Robot("rb-1", store, "s-1")));
        when(users.findById("u-1"))
                .thenReturn(Optional.of(new UserAccount("u-1", Role.COMPANY_ADMIN, "co-1", true)));

        assertThat(find(ResourceType.COMPANY, "co-1")).contains(Target.company("co-1"));
        assertThat(find(ResourceType.STORE, "st-1")).contains(Target.store("co-1", "st-1"));
        assertThat(find(ResourceType.ROBOT, "rb-1")).contains(Target.robot("co-1", "st-1"));
        assertThat(find(ResourceType.USER, "u-1")).contains(Target.user("co-1"));
    }

    @Test
    void findsNothingForAnUnknownId() {
        assertThat(find(ResourceType.STORE, "st-9")).isEmpty();
    }

    private Optional<Target> find(ResourceType type, String id) {
        return lookup.find(new ResourceRef(type, id));
    }
}
