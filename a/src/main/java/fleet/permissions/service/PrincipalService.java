package fleet.permissions.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import fleet.permissions.Constants;
import fleet.permissions.domain.Principal;
import java.util.Optional;

/** Loads people and remembers them for a short time. */
public class PrincipalService {

    private final PrincipalSource source;
    private final Cache<String, Optional<Principal>> cache;

    public PrincipalService(PrincipalSource source, Ticker ticker) {
        this.source = source;
        // Expiry counts from the write, so that a busy user cannot keep old access alive.
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(Constants.PrincipalService.CACHE_TIME)
                .maximumSize(Constants.PrincipalService.CACHE_SIZE)
                .ticker(ticker)
                .build();
    }

    public Optional<Principal> find(String userId) {
        return cache.get(userId, source::find);
    }

    public void forget(String userId) {
        cache.invalidate(userId);
    }

    public void forgetAll() {
        cache.invalidateAll();
    }
}
