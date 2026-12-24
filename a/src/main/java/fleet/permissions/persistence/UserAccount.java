package fleet.permissions.persistence;

import fleet.common.Constants;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import org.hibernate.annotations.Filter;

/** A user as the target of an access check. The details of a caller are read through a database function. */
@Entity
@Table(name = "users")
@Filter(name = Constants.TenantFilter.NAME, condition = Constants.TenantFilter.COMPANY_ID_CONDITION)
public class UserAccount {

    @Id
    private String id;

    @Column(name = Constants.COMPANY_ID_COLUMN)
    private String companyId;

    protected UserAccount() {}

    public UserAccount(String id, String companyId) {
        this.id = Objects.requireNonNull(id, "id");
        this.companyId = companyId;
    }

    public String getId() {
        return id;
    }

    public String getCompanyId() {
        return companyId;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof UserAccount user && id.equals(user.getId());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }
}
