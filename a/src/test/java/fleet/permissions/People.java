package fleet.permissions;

import fleet.permissions.domain.Principal;
import fleet.permissions.domain.Role;
import java.util.Set;

/** The people used by the tests. Company co-1 owns st-1 and st-2, and company co-2 owns st-3. */
public final class People {

    private People() {}

    public static Principal admin() {
        return person(Role.ADMIN, null, Set.of(), Set.of(), Set.of());
    }

    public static Principal managerOfCompany() {
        return person(Role.ACCOUNT_MANAGER, null, Set.of("co-1"), Set.of(), Set.of());
    }

    public static Principal managerOfStore() {
        return person(Role.ACCOUNT_MANAGER, null, Set.of(), Set.of("st-1"), Set.of("co-1"));
    }

    public static Principal companyAdmin() {
        return person(Role.COMPANY_ADMIN, "co-1", Set.of(), Set.of(), Set.of());
    }

    public static Principal companyUser() {
        return person(Role.COMPANY_USER, "co-1", Set.of(), Set.of("st-1"), Set.of("co-1"));
    }

    public static Principal inactiveAdmin() {
        return new Principal("u-gone", Role.ADMIN, null, Set.of(), Set.of(), Set.of(), false);
    }

    private static Principal person(
            Role role, String companyId, Set<String> companies, Set<String> stores, Set<String> storeCompanies) {
        return new Principal("u-1", role, companyId, companies, stores, storeCompanies, true);
    }
}
