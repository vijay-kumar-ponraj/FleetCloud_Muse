package fleet.permissions.domain;

import fleet.common.domain.Action;
import fleet.common.domain.ResourceType;
import java.util.HashSet;
import java.util.Set;

/** The only place that holds the permission rules. */
public class AuthzPolicy {

    public boolean allows(Principal principal, Action action, Target target) {
        if (!principal.active()) {
            return false;
        }
        return switch (principal.role()) {
            case ADMIN -> true;
            case ACCOUNT_MANAGER -> managerAllows(principal, target);
            case COMPANY_ADMIN -> principal.companyId().equals(target.companyId());
            case COMPANY_USER -> userAllows(principal, action, target);
        };
    }

    /** The companies whose data may be touched at all. The database enforces this boundary. */
    public CompanyScope tenantScope(Principal principal) {
        if (!principal.active()) {
            return CompanyScope.NOTHING;
        }
        return switch (principal.role()) {
            case ADMIN -> CompanyScope.EVERYTHING;
            case ACCOUNT_MANAGER -> {
                Set<String> companies = new HashSet<>(principal.assignedCompanyIds());
                companies.addAll(principal.assignedStoreCompanyIds());
                yield new CompanyScope(false, companies);
            }
            case COMPANY_ADMIN, COMPANY_USER -> own(principal);
        };
    }

    /** The companies, and their users, that the person can list. */
    public CompanyScope companyScope(Principal principal) {
        if (!principal.active()) {
            return CompanyScope.NOTHING;
        }
        return switch (principal.role()) {
            case ADMIN -> CompanyScope.EVERYTHING;
            case ACCOUNT_MANAGER -> new CompanyScope(false, principal.assignedCompanyIds());
            case COMPANY_ADMIN -> own(principal);
            case COMPANY_USER -> CompanyScope.NOTHING;
        };
    }

    /** The stores, and so the robots, that the person can list. */
    public StoreScope storeScope(Principal principal) {
        if (!principal.active()) {
            return StoreScope.NOTHING;
        }
        return switch (principal.role()) {
            case ADMIN -> StoreScope.EVERYTHING;
            case ACCOUNT_MANAGER ->
                new StoreScope(false, principal.assignedCompanyIds(), principal.assignedStoreIds());
            case COMPANY_ADMIN -> new StoreScope(false, Set.of(principal.companyId()), Set.of());
            case COMPANY_USER -> new StoreScope(false, Set.of(), principal.assignedStoreIds());
        };
    }

    private static CompanyScope own(Principal principal) {
        return new CompanyScope(false, Set.of(principal.companyId()));
    }

    private static boolean managerAllows(Principal principal, Target target) {
        boolean wholeCompany =
                target.companyId() != null && principal.assignedCompanyIds().contains(target.companyId());
        boolean singleStore =
                target.storeId() != null && principal.assignedStoreIds().contains(target.storeId());
        return wholeCompany || singleStore;
    }

    private static boolean userAllows(Principal principal, Action action, Target target) {
        boolean assigned = principal.companyId().equals(target.companyId())
                && target.storeId() != null
                && principal.assignedStoreIds().contains(target.storeId());
        return assigned && (Action.READ == action || ResourceType.ROBOT == target.type());
    }
}
