package fleet.permissions.domain;

import java.util.Set;

/**
 * The person making a request.
 *
 * @param companyId the own company of a company role, and null for staff
 * @param assignedCompanyIds companies assigned to an account manager
 * @param assignedStoreIds stores assigned to an account manager or a company user
 * @param assignedStoreCompanyIds the companies of the assigned stores
 */
public record Principal(
        String id,
        Role role,
        String companyId,
        Set<String> assignedCompanyIds,
        Set<String> assignedStoreIds,
        Set<String> assignedStoreCompanyIds,
        boolean active) {

    public Principal {
        assignedCompanyIds = Set.copyOf(assignedCompanyIds);
        assignedStoreIds = Set.copyOf(assignedStoreIds);
        assignedStoreCompanyIds = Set.copyOf(assignedStoreCompanyIds);
    }
}
