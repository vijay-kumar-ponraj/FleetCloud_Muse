package fleet.permissions.domain;

import static fleet.common.domain.Action.READ;
import static fleet.common.domain.Action.WRITE;
import static org.assertj.core.api.Assertions.assertThat;

import fleet.permissions.People;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AuthzPolicyTest {

    private final AuthzPolicy policy = new AuthzPolicy();

    private static final Target OWN_COMPANY = Target.company("co-1");
    private static final Target OTHER_COMPANY = Target.company("co-2");
    private static final Target ASSIGNED_STORE = Target.store("co-1", "st-1");
    private static final Target SIBLING_STORE = Target.store("co-1", "st-2");
    private static final Target OTHER_STORE = Target.store("co-2", "st-3");
    private static final Target ASSIGNED_ROBOT = Target.robot("co-1", "st-1");
    private static final Target SIBLING_ROBOT = Target.robot("co-1", "st-2");
    private static final Target OTHER_ROBOT = Target.robot("co-2", "st-3");
    private static final Target OWN_USER = Target.user("co-1");
    private static final Target OTHER_USER = Target.user("co-2");
    private static final Target STAFF_USER = Target.user(null);

    private static final List<Target> ALL = List.of(
            OWN_COMPANY, OTHER_COMPANY, ASSIGNED_STORE, SIBLING_STORE, OTHER_STORE, ASSIGNED_ROBOT,
            SIBLING_ROBOT, OTHER_ROBOT, OWN_USER, OTHER_USER, STAFF_USER);

    static Stream<Arguments> access() {
        List<Target> wholeCompany =
                List.of(OWN_COMPANY, ASSIGNED_STORE, SIBLING_STORE, ASSIGNED_ROBOT, SIBLING_ROBOT, OWN_USER);
        return Stream.of(
                Arguments.of(People.admin(), ALL, ALL),
                Arguments.of(People.managerOfCompany(), wholeCompany, wholeCompany),
                Arguments.of(
                        People.managerOfStore(),
                        List.of(ASSIGNED_STORE, ASSIGNED_ROBOT),
                        List.of(ASSIGNED_STORE, ASSIGNED_ROBOT)),
                Arguments.of(People.companyAdmin(), wholeCompany, wholeCompany),
                Arguments.of(
                        People.companyUser(), List.of(ASSIGNED_STORE, ASSIGNED_ROBOT), List.of(ASSIGNED_ROBOT)),
                Arguments.of(People.inactiveAdmin(), List.of(), List.of()));
    }

    @ParameterizedTest
    @MethodSource("access")
    void allowsExactlyTheRecordsOfTheRole(Principal person, List<Target> readable, List<Target> writable) {
        assertThat(ALL.stream().filter(target -> policy.allows(person, READ, target)))
                .containsExactlyInAnyOrderElementsOf(readable);
        assertThat(ALL.stream().filter(target -> policy.allows(person, WRITE, target)))
                .containsExactlyInAnyOrderElementsOf(writable);
    }

    @ParameterizedTest
    @MethodSource("access")
    void storeScopeAgreesWithTheReadRule(Principal person, List<Target> readable, List<Target> writable) {
        StoreScope scope = policy.storeScope(person);

        assertThat(ALL.stream().filter(target -> target.storeId() != null))
                .allSatisfy(target -> assertThat(scope.includes(target.companyId(), target.storeId()))
                        .isEqualTo(policy.allows(person, READ, target)));
    }

    @Test
    void tenantScopeCoversTheCompaniesOfAssignedStores() {
        assertThat(policy.tenantScope(People.managerOfStore())).isEqualTo(new CompanyScope(false, Set.of("co-1")));
        assertThat(policy.tenantScope(People.admin())).isEqualTo(CompanyScope.EVERYTHING);
        assertThat(policy.tenantScope(People.inactiveAdmin())).isEqualTo(CompanyScope.NOTHING);
    }

    @Test
    void companyScopeLeavesOutRolesThatCannotReadCompanies() {
        assertThat(policy.companyScope(People.companyUser())).isEqualTo(CompanyScope.NOTHING);
        assertThat(policy.companyScope(People.managerOfStore())).isEqualTo(CompanyScope.NOTHING);
        assertThat(policy.companyScope(People.companyAdmin())).isEqualTo(new CompanyScope(false, Set.of("co-1")));
    }

    @Test
    void anInactivePersonCanListNothing() {
        assertThat(policy.companyScope(People.inactiveAdmin())).isEqualTo(CompanyScope.NOTHING);
        assertThat(policy.storeScope(People.inactiveAdmin())).isEqualTo(StoreScope.NOTHING);
    }
}
