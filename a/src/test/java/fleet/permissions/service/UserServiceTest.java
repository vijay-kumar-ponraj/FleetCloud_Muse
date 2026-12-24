package fleet.permissions.service;

import fleet.common.domain.ConflictException;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.mockito.ArgumentMatchers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fleet.common.domain.ForbiddenException;
import fleet.common.domain.InvalidRequestException;
import fleet.common.domain.NotFoundException;
import fleet.common.persistence.Company;
import fleet.common.persistence.Store;
import fleet.permissions.People;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Principal;
import fleet.permissions.domain.Role;
import fleet.permissions.persistence.AssignedStore;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.StoreRepository;
import fleet.permissions.persistence.UserAccount;
import fleet.permissions.persistence.UserAccountRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserServiceTest {

    private final UserAccountRepository users = mock(UserAccountRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final StoreRepository stores = mock(StoreRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final PrincipalService principals = mock(PrincipalService.class);
    private final TenantContext context = new TenantContext();
    private final UserService service = new UserService(
            users, companies, stores, entityManager, new AuthzPolicy(), context, principals);
    private final UserAccount member = new UserAccount("u-7", Role.COMPANY_USER, "co-1", true);

    @BeforeEach
    void records() {
        Company own = new Company("co-1", "One");
        when(companies.findById("co-1")).thenReturn(Optional.of(own));
        when(stores.findById("st-1")).thenReturn(Optional.of(new Store("st-1", own, "A")));
        when(stores.findById("st-3"))
                .thenReturn(Optional.of(new Store("st-3", new Company("co-2", "Two"), "C")));
        when(users.findById("u-7")).thenReturn(Optional.of(member));
        when(users.findById("u-staff"))
                .thenReturn(Optional.of(new UserAccount("u-staff", Role.ADMIN, null, true)));
    }

    @Test
    void deactivatesAUserAndForgetsTheCachedCopy() {
        UserResponse updated =
                as(People.companyAdmin(), () -> service.update("u-7", new UpdateUserRequest(null, false)));

        assertThat(updated.active()).isFalse();
        verify(principals).forget("u-7");
    }

    @Test
    void hidesStaffFromACompanyAdmin() {
        assertThatThrownBy(() -> as(People.companyAdmin(), () -> service.get("u-staff")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void forbidsACompanyAdminToCreateStaff() {
        CreateUserRequest request = new CreateUserRequest("u-9", "admin", null);

        assertThatThrownBy(() -> as(People.companyAdmin(), () -> service.create(request)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requiresACompanyForACompanyRole() {
        CreateUserRequest request = new CreateUserRequest("u-9", "company_user", null);

        assertThatThrownBy(() -> as(People.admin(), () -> service.create(request)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void createsAUserInTheOwnCompany() {
        as(People.companyAdmin(), () -> service.create(new CreateUserRequest("u-9", "company_user", "co-1")));

        verify(entityManager).persist(any(UserAccount.class));
    }

    @Test
    void doesNotTurnACompanyUserIntoStaff() {
        UpdateUserRequest request = new UpdateUserRequest("admin", null);

        assertThatThrownBy(() -> as(People.admin(), () -> service.update("u-7", request)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void assignsStoresOfTheSameCompanyOnly() {
        AssignmentsRequest foreign = new AssignmentsRequest(Set.of(), Set.of("st-3"));
        assertThatThrownBy(() -> assign(foreign)).isInstanceOf(InvalidRequestException.class);

        assign(new AssignmentsRequest(Set.of(), Set.of("st-1")));

        assertThat(member.getStores()).containsExactly(new AssignedStore("co-1", "st-1"));
    }

    private void assign(AssignmentsRequest request) {
        as(People.companyAdmin(), () -> {
            service.assign("u-7", request);
            return null;
        });
    }

    private <T> T as(Principal person, Supplier<T> work) {
        return context.callAs(person, work::get);
    }

    @Test
    void listsAndReturnsUsers() {
        when(users.findBy(ArgumentMatchers.<Specification<UserAccount>>any(), any())).thenReturn(List.of(member));

        assertThat(as(People.companyAdmin(), () -> service.list(null, 5)).items()).hasSize(1);
        assertThat(as(People.companyAdmin(), () -> service.get("u-7")).role()).isEqualTo("company_user");
    }

    @Test
    void changesACompanyRoleAndClearsTheAssignments() {
        assign(new AssignmentsRequest(Set.of(), Set.of("st-1")));

        UpdateUserRequest promote = new UpdateUserRequest("company_admin", null);
        as(People.companyAdmin(), () -> service.update("u-7", promote));

        assertThat(member.getRole()).isEqualTo(Role.COMPANY_ADMIN);
        assertThat(member.getStores()).isEmpty();
    }

    @Test
    void keepsTheAssignmentsWhenTheRoleStaysTheSame() {
        assign(new AssignmentsRequest(Set.of(), Set.of("st-1")));

        as(People.companyAdmin(), () -> service.update("u-7", new UpdateUserRequest("company_user", null)));

        assertThat(member.getStores()).hasSize(1);
    }

    @Test
    void assignsCompaniesAndStoresToAnAccountManager() {
        UserAccount manager = manager();
        when(companies.existsById("co-1")).thenReturn(true);

        as(People.admin(), () -> {
            service.assign("u-am", new AssignmentsRequest(Set.of("co-1"), Set.of("st-3")));
            return null;
        });

        assertThat(manager.getManagedCompanyIds()).containsExactly("co-1");
        assertThat(manager.getManagedStores()).containsExactly(new AssignedStore("co-2", "st-3"));
    }

    @Test
    void rejectsAssignmentsThatDoNotFitTheRoleOrDoNotExist() {
        manager();

        assertRejected("u-am", new AssignmentsRequest(Set.of("co-9"), Set.of()));
        assertRejected("u-am", new AssignmentsRequest(Set.of(), Set.of("st-9")));
        assertRejected("u-7", new AssignmentsRequest(Set.of("co-1"), Set.of()));
        assertRejected("u-staff", new AssignmentsRequest(Set.of(), Set.of()));
    }

    @Test
    void rejectsUnknownCompaniesAndTakenIds() {
        CreateUserRequest unknown = new CreateUserRequest("u-9", "company_user", "co-9");
        CreateUserRequest taken = new CreateUserRequest("u-7", "company_user", "co-1");
        CreateUserRequest staffWithCompany = new CreateUserRequest("u-9", "admin", "co-1");
        when(users.existsById("u-7")).thenReturn(true);

        assertThatThrownBy(() -> as(People.admin(), () -> service.create(unknown)))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> as(People.admin(), () -> service.create(taken)))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> as(People.admin(), () -> service.create(staffWithCompany)))
                .isInstanceOf(InvalidRequestException.class);
    }

    private UserAccount manager() {
        UserAccount manager = new UserAccount("u-am", Role.ACCOUNT_MANAGER, null, true);
        when(users.findById("u-am")).thenReturn(Optional.of(manager));
        return manager;
    }

    private void assertRejected(String id, AssignmentsRequest request) {
        assertThatThrownBy(() -> as(People.admin(), () -> {
                    service.assign(id, request);
                    return null;
                }))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void logsEachChange() {
        try (fleet.common.logging.CapturedLogs logs = new fleet.common.logging.CapturedLogs()) {
            as(People.companyAdmin(), () -> service.create(new CreateUserRequest("u-9", "company_user", "co-1")));
            as(People.companyAdmin(), () -> service.update("u-7", new UpdateUserRequest(null, false)));
            assign(new AssignmentsRequest(Set.of(), Set.of("st-1")));

            assertThat(logs.lines()).map(line -> line.split(" ")[1]).containsExactly("[USER.CREATED]", "[USER.UPDATED]", "[USER.ASSIGNED]");
        }
    }
}
