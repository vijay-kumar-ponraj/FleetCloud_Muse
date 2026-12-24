package fleet.common.persistence;

import fleet.common.Constants;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import org.hibernate.Session;

/**
 * Limits entity queries and lookups by id to the companies that a caller may access. It does not apply
 * to native queries or bulk statements, which row-level security covers.
 */
public final class TenantFilter {

    private TenantFilter() {}

    /** Turns the filter on for the current persistence context. */
    public static void enable(EntityManager entityManager, Collection<String> companyIds) {
        entityManager.unwrap(Session.class)
                .enableFilter(Constants.TenantFilter.NAME)
                .setParameterList(
                        Constants.TenantFilter.PARAMETER,
                        companyIds.isEmpty() ? Constants.TenantFilter.NO_COMPANY : companyIds);
    }
}
