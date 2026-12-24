package fleet.permissions.service;

import com.github.benmanes.caffeine.cache.Ticker;
import fleet.permissions.domain.Principal;
import java.util.Optional;

/** Loads people and remembers them for a short time. */
public class PrincipalService {

    public PrincipalService(PrincipalSource source, Ticker ticker) {}

    public Optional<Principal> find(String userId) {
        throw new UnsupportedOperationException();
    }

    public void forget(String userId) {
        throw new UnsupportedOperationException();
    }
}
