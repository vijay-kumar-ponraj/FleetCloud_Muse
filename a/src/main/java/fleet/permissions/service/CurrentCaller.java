package fleet.permissions.service;

import fleet.common.domain.Caller;
import fleet.permissions.domain.Role;
import org.springframework.stereotype.Component;

@Component
public class CurrentCaller implements Caller {

    private final TenantContext context;

    public CurrentCaller(TenantContext context) {
        this.context = context;
    }

    @Override
    public boolean isAdmin() {
        return context.current()
                .filter(person -> person.active() && Role.ADMIN == person.role())
                .isPresent();
    }
}
