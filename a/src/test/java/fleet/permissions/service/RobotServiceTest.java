package fleet.permissions.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fleet.common.domain.InvalidRequestException;
import fleet.common.domain.NotFoundException;
import fleet.common.persistence.Company;
import fleet.common.persistence.Robot;
import fleet.common.persistence.Store;
import fleet.permissions.People;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Principal;
import fleet.permissions.persistence.RobotRepository;
import fleet.permissions.persistence.StoreRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RobotServiceTest {

    private final RobotRepository robots = mock(RobotRepository.class);
    private final StoreRepository stores = mock(StoreRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final TenantContext context = new TenantContext();
    private final RobotService service =
            new RobotService(robots, stores, entityManager, new AuthzPolicy(), context);
    private final Store first = new Store("st-1", new Company("co-1", "One"), "A");
    private final Store sibling = new Store("st-2", new Company("co-1", "One"), "B");
    private final Store foreign = new Store("st-3", new Company("co-2", "Two"), "C");

    @BeforeEach
    void records() {
        when(stores.findById("st-1")).thenReturn(Optional.of(first));
        when(stores.findById("st-2")).thenReturn(Optional.of(sibling));
        when(stores.findById("st-3")).thenReturn(Optional.of(foreign));
        when(robots.findById("rb-1")).thenReturn(Optional.of(new Robot("rb-1", first, "s-1")));
    }

    @Test
    void changesTheSerialOfARobotInAnAssignedStore() {
        RobotResponse updated = as(
                People.companyUser(), () -> service.update("rb-1", new UpdateRobotRequest(null, "s-2")));

        assertThat(updated).isEqualTo(new RobotResponse("rb-1", "co-1", "st-1", "s-2"));
    }

    @Test
    void doesNotMoveARobotToAStoreThatTheCallerCannotSee() {
        UpdateRobotRequest move = new UpdateRobotRequest("st-2", null);

        assertThatThrownBy(() -> as(People.companyUser(), () -> service.update("rb-1", move)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void doesNotMoveARobotToAnotherCompany() {
        UpdateRobotRequest move = new UpdateRobotRequest("st-3", null);

        assertThatThrownBy(() -> as(People.admin(), () -> service.update("rb-1", move)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void createsARobotInAnAssignedStore() {
        as(People.managerOfStore(), () -> service.create(new CreateRobotRequest("rb-9", "st-1", "s-9")));

        verify(entityManager).persist(any(Robot.class));
    }

    private <T> T as(Principal person, Supplier<T> work) {
        return context.callAs(person, work::get);
    }
}
