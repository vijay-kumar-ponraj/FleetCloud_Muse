package fleet.common.persistence;

import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import org.hibernate.Session;

/**
 * Limits entity queries and lookups by id to the companies that a caller may access. It does not apply
 * to native queries or bulk statements, which row-level security covers.
 */
public final class TenantFilter {

    public static final String NAME = "tenant";
    public static final String PARAMETER = "companyIds";

    /** Hibernate cannot bind an empty list, so this id, which no company can have, stands for none. */
    private static final List<String> NO_COMPANY = List.of("");

    private TenantFilter() {}

    /** Turns the filter on for the current persistence context. */
    public static void enable(EntityManager entityManager, Collection<String> companyIds) {
        entityManager.unwrap(Session.class)
                .enableFilter(NAME)
                .setParameterList(PARAMETER, companyIds.isEmpty() ? NO_COMPANY : companyIds);
    }
}
