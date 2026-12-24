package fleet.permissions.service;

import fleet.common.domain.ConflictException;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.mockito.ArgumentMatchers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fleet.common.domain.ForbiddenException;
import fleet.common.domain.NotFoundException;
import fleet.common.persistence.Company;
import fleet.common.persistence.Store;
import fleet.permissions.People;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Principal;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.StoreRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StoreServiceTest {

    private final StoreRepository stores = mock(StoreRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final TenantContext context = new TenantContext();
    private final StoreService service =
            new StoreService(stores, companies, entityManager, new AuthzPolicy(), context);
    private final Company company = new Company("co-1", "One");
    private final Store store = new Store("st-1", company, "Main");

    @BeforeEach
    void records() {
        when(companies.findById("co-1")).thenReturn(Optional.of(company));
        when(stores.findById("st-1")).thenReturn(Optional.of(store));
    }

    @Test
    void returnsAReadableStore() {
        assertThat(as(People.companyUser(), () -> service.get("st-1")))
                .isEqualTo(new StoreResponse("st-1", "co-1", "Main"));
    }

    @Test
    void forbidsACompanyUserToRenameAStore() {
        assertThatThrownBy(() -> as(People.companyUser(), () -> service.rename("st-1", new RenameRequest("x"))))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createsAStoreInTheOwnCompany() {
        as(People.companyAdmin(), () -> service.create(new CreateStoreRequest("st-9", "co-1", "New")));

        verify(entityManager).persist(any(Store.class));
    }

    @Test
    void reportsAnUnknownCompanyAsMissing() {
        CreateStoreRequest request = new CreateStoreRequest("st-9", "co-2", "New");

        assertThatThrownBy(() -> as(People.companyAdmin(), () -> service.create(request)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void doesNotDeleteAStoreThatTheCallerCannotSee() {
        assertThatThrownBy(() -> as(People.companyUser(), () -> {
                    service.delete("st-2");
                    return null;
                }))
                .isInstanceOf(NotFoundException.class);
        verify(stores, never()).delete(any(Store.class));
    }

    private <T> T as(Principal person, Supplier<T> work) {
        return context.callAs(person, work::get);
    }

    @Test
    void listsStores() {
        when(stores.findBy(ArgumentMatchers.<Specification<Store>>any(), any())).thenReturn(List.of(store));

        assertThat(as(People.companyAdmin(), () -> service.list(null, 5)).items())
                .containsExactly(new StoreResponse("st-1", "co-1", "Main"));
    }

    @Test
    void renamesAndDeletesAStoreOfTheOwnCompany() {
        assertThat(as(People.companyAdmin(), () -> service.rename("st-1", new RenameRequest("x"))).name())
                .isEqualTo("x");

        delete(People.companyAdmin(), "st-1");

        verify(stores).delete(store);
    }

    @Test
    void forbidsACompanyUserToDeleteAStore() {
        assertThatThrownBy(() -> delete(People.companyUser(), "st-1")).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void forbidsAStoreAssignedManagerToCreateAStore() {
        CreateStoreRequest request = new CreateStoreRequest("st-9", "co-1", "New");

        assertThatThrownBy(() -> as(People.managerOfStore(), () -> service.create(request)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void rejectsAnIdThatIsTaken() {
        when(stores.existsById("st-1")).thenReturn(true);
        CreateStoreRequest request = new CreateStoreRequest("st-1", "co-1", "New");

        assertThatThrownBy(() -> as(People.admin(), () -> service.create(request)))
                .isInstanceOf(ConflictException.class);
    }

    private void delete(Principal person, String id) {
        as(person, () -> {
            service.delete(id);
            return null;
        });
    }

    @Test
    void logsEachChange() {
        try (fleet.common.logging.CapturedLogs logs = new fleet.common.logging.CapturedLogs()) {
            as(People.companyAdmin(), () -> service.create(new CreateStoreRequest("st-9", "co-1", "New")));
            as(People.companyAdmin(), () -> service.rename("st-1", new RenameRequest("x")));
            delete(People.companyAdmin(), "st-1");

            assertThat(logs.lines()).map(line -> line.split(" ")[1]).containsExactly("[STORE.CREATED]", "[STORE.RENAMED]", "[STORE.DELETED]");
        }
    }
}
