package fleet.permissions.domain;

import java.util.Set;

/** A set of companies, or all of them. */
public record CompanyScope(boolean all, Set<String> companyIds) {

    public static final CompanyScope EVERYTHING = new CompanyScope(true, Set.of());
    public static final CompanyScope NOTHING = new CompanyScope(false, Set.of());

    public CompanyScope {
        companyIds = Set.copyOf(companyIds);
    }
}
