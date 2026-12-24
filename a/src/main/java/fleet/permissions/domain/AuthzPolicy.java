package fleet.permissions.domain;

import fleet.common.domain.Action;

/** The only place that holds the permission rules. */
public class AuthzPolicy {

    public boolean allows(Principal principal, Action action, Target target) {
        throw new UnsupportedOperationException();
    }

    /** The companies whose data may be touched at all. The database enforces this boundary. */
    public CompanyScope tenantScope(Principal principal) {
        throw new UnsupportedOperationException();
    }

    /** The companies, and their users, that the person can list. */
    public CompanyScope companyScope(Principal principal) {
        throw new UnsupportedOperationException();
    }

    public StoreScope storeScope(Principal principal) {
        throw new UnsupportedOperationException();
    }
}
