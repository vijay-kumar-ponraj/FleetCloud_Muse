package fleet.permissions.service;

import fleet.common.domain.AccessCheck;
import fleet.common.domain.Action;
import fleet.common.domain.ResourceRef;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Principal;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class AccessService implements AccessCheck {

    private final PrincipalService principals;
    private final TargetLookup targets;
    private final AuthzPolicy policy;
    private final TenantContext context;

    public AccessService(
            PrincipalService principals, TargetLookup targets, AuthzPolicy policy, TenantContext context) {
        this.principals = principals;
        this.targets = targets;
        this.policy = policy;
        this.context = context;
    }

    @Override
    public boolean isAllowed(String userId, Action action, ResourceRef resource) {
        Optional<Principal> person = principals.find(userId);
        return person.isPresent()
                && context.callAs(person.get(), () -> targets.find(resource))
                        .map(target -> policy.allows(person.get(), action, target))
                        .orElse(false);
    }
}
