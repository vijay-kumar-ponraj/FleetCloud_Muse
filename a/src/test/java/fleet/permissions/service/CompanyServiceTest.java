package fleet.permissions.service;

import static org.mockito.ArgumentMatchers.eq;
import fleet.common.domain.Action;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.InvalidRequestException;
import fleet.common.domain.NotFoundException;
import fleet.common.domain.PageCursor;
import fleet.common.persistence.Company;
import fleet.permissions.People;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Principal;
import fleet.permissions.persistence.CompanyRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.data.jpa.domain.Specification;

class CompanyServiceTest {

    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final TenantContext context = new TenantContext();
    private final CompanyService service =
            new CompanyService(companies, entityManager, new AuthzPolicy(), context);

    @Test
    void returnsACursorWhenThereAreMoreCompanies() {
        when(companies.findBy(ArgumentMatchers.<Specification<Company>>any(), any()))
                .thenReturn(List.of(new Company("co-1", "One"), new Company("co-2", "Two")));

        CursorPage<CompanyResponse> page = as(People.admin(), () -> service.list(null, 1));

        assertThat(page.items()).containsExactly(new CompanyResponse("co-1", "One"));
        assertThat(page.nextCursor()).isNotEqualTo("co-1");
        assertThat(PageCursor.decode("companies", page.nextCursor())).isEqualTo("co-1");
    }

    @Test
    void hasNoNextCursorOnTheLastPage() {
        when(companies.findBy(ArgumentMatchers.<Specification<Company>>any(), any()))
                .thenReturn(List.of(new Company("co-1", "One")));

        assertThat(as(People.admin(), () -> service.list(null, 1)).nextCursor()).isNull();
    }

    @Test
    void rejectsACursorFromAnotherList() {
        String cursor = PageCursor.encode("robots", "rb-1");

        assertThatThrownBy(() -> as(People.admin(), () -> service.list(cursor, 1)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void hidesACompanyThatTheCallerMayNotRead() {
        when(companies.findById("co-1")).thenReturn(Optional.of(new Company("co-1", "One")));

        assertThatThrownBy(() -> as(People.companyUser(), () -> service.get("co-1")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void letsOnlyAnAdminCreateACompany() {
        CreateCompanyRequest request = new CreateCompanyRequest("co-9", "Nine");

        assertThatThrownBy(() -> as(People.companyAdmin(), () -> service.create(request)))
                .isInstanceOf(ForbiddenException.class);
        as(People.admin(), () -> service.create(request));
        verify(entityManager).persist(any(Company.class));
    }

    @Test
    void rejectsAnIdThatIsTaken() {
        when(companies.existsById("co-1")).thenReturn(true);

        assertThatThrownBy(() -> as(People.admin(), () -> service.create(new CreateCompanyRequest("co-1", "x"))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void renamesAnAssignedCompany() {
        when(companies.findById("co-1")).thenReturn(Optional.of(new Company("co-1", "One")));

        CompanyResponse renamed =
                as(People.managerOfCompany(), () -> service.rename("co-1", new RenameRequest("Uno")));

        assertThat(renamed.name()).isEqualTo("Uno");
    }

    private <T> T as(Principal person, java.util.function.Supplier<T> work) {
        return context.callAs(person, work::get);
    }

    @Test
    void returnsAReadableCompany() {
        when(companies.findById("co-1")).thenReturn(Optional.of(new Company("co-1", "One")));

        assertThat(as(People.companyAdmin(), () -> service.get("co-1")).name()).isEqualTo("One");
    }

    @Test
    void forbidsARoleWithoutWriteAccessToRename() {
        when(companies.findById("co-1")).thenReturn(Optional.of(new Company("co-1", "One")));

        // The inactive person reads nothing, so the record is reported as missing before any write check.
        assertThatThrownBy(() -> as(People.inactiveAdmin(), () -> service.rename("co-1", new RenameRequest("x"))))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void refusesToRenameWhenThePolicyAllowsOnlyReading() {
        AuthzPolicy readOnly = mock(AuthzPolicy.class);
        when(readOnly.allows(any(), eq(Action.READ), any())).thenReturn(true);
        CompanyService service = new CompanyService(companies, entityManager, readOnly, context);
        when(companies.findById("co-1")).thenReturn(Optional.of(new Company("co-1", "One")));

        assertThatThrownBy(() -> as(People.admin(), () -> service.rename("co-1", new RenameRequest("x"))))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void logsEachChange() {
        try (fleet.common.logging.CapturedLogs logs = new fleet.common.logging.CapturedLogs()) {
            as(People.admin(), () -> service.create(new CreateCompanyRequest("co-9", "Nine")));
            when(companies.findById("co-1")).thenReturn(Optional.of(new Company("co-1", "One")));
            as(People.admin(), () -> service.rename("co-1", new RenameRequest("Uno")));

            assertThat(logs.lines()).map(line -> line.split(" ")[1]).containsExactly("[COMPANY.CREATED]", "[COMPANY.RENAMED]");
        }
    }
}
