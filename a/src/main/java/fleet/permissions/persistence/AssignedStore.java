package fleet.permissions.persistence;

import fleet.common.Constants;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** A store that is assigned to a user, with the company of that store. */
@Embeddable
public record AssignedStore(
        @Column(name = Constants.COMPANY_ID_COLUMN) String companyId,
        @Column(name = "store_id") String storeId) {}
