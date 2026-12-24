package fleet.permissions.persistence;

import fleet.common.Constants;
import fleet.permissions.domain.Role;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "users")
@Filter(name = Constants.TenantFilter.NAME, condition = Constants.TenantFilter.COMPANY_ID_CONDITION)
public class UserAccount {

    @Id
    private String id;

    @Version
    private long version;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Column(name = Constants.COMPANY_ID_COLUMN)
    private String companyId;

    private boolean active;

    /** Stores of a company user. */
    @ElementCollection
    @CollectionTable(name = "user_stores", joinColumns = @JoinColumn(name = "user_id"))
    private Set<AssignedStore> stores = new HashSet<>();

    /** Companies of an account manager. */
    @ElementCollection
    @CollectionTable(name = "am_companies", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = Constants.COMPANY_ID_COLUMN)
    private Set<String> managedCompanyIds = new HashSet<>();

    /** Single stores of an account manager. */
    @ElementCollection
    @CollectionTable(name = "am_stores", joinColumns = @JoinColumn(name = "user_id"))
    private Set<AssignedStore> managedStores = new HashSet<>();

    protected UserAccount() {}

    public UserAccount(String id, Role role, String companyId, boolean active) {
        this.id = Objects.requireNonNull(id, "id");
        this.role = Objects.requireNonNull(role, "role");
        this.companyId = companyId;
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public Role getRole() {
        return role;
    }

    public String getCompanyId() {
        return companyId;
    }

    public boolean isActive() {
        return active;
    }

    public Set<AssignedStore> getStores() {
        return Set.copyOf(stores);
    }

    public Set<String> getManagedCompanyIds() {
        return Set.copyOf(managedCompanyIds);
    }

    public Set<AssignedStore> getManagedStores() {
        return Set.copyOf(managedStores);
    }

    public void changeRole(Role newRole) {
        this.role = Objects.requireNonNull(newRole, "role");
    }

    public void setActive(boolean newActive) {
        this.active = newActive;
    }

    public void assignStores(Collection<AssignedStore> assigned) {
        stores.clear();
        stores.addAll(assigned);
    }

    public void assignManaged(Collection<String> companyIds, Collection<AssignedStore> assigned) {
        managedCompanyIds.clear();
        managedCompanyIds.addAll(companyIds);
        managedStores.clear();
        managedStores.addAll(assigned);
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
