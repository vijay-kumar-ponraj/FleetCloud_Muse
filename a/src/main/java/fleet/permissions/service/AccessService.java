package fleet.permissions.service;

import fleet.common.domain.AccessCheck;
import fleet.common.domain.Action;
import fleet.common.domain.ResourceRef;
import fleet.permissions.domain.AuthzPolicy;

public class AccessService implements AccessCheck {

    public AccessService(
            PrincipalService principals, TargetLookup targets, AuthzPolicy policy, TenantContext context) {}

    @Override
    public boolean isAllowed(String userId, Action action, ResourceRef resource) {
        throw new UnsupportedOperationException();
    }
}
