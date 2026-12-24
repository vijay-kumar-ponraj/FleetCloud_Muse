package fleet.permissions.service;

import fleet.permissions.domain.Principal;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Holds the person that the current work is done for. */
@Component
public class TenantContext {

    private final ScopedValue<Principal> principal = ScopedValue.newInstance();

    public <T, X extends Throwable> T callAs(Principal person, ScopedValue.CallableOp<T, X> work) throws X {
        return ScopedValue.where(principal, person).call(work);
    }

    public Optional<Principal> current() {
        return principal.isBound() ? Optional.of(principal.get()) : Optional.empty();
    }

    public Principal require() {
        return current().orElseThrow(() -> new IllegalStateException("No person is bound to this work"));
    }
}
