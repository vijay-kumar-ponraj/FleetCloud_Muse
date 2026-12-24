package fleet.common.persistence;

import fleet.common.Constants;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Objects;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "stores")
@Filter(name = Constants.TenantFilter.NAME, condition = Constants.TenantFilter.COMPANY_ID_CONDITION)
public class Store {

    @Id
    private String id;

    @Version
    private long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = Constants.COMPANY_ID_COLUMN, insertable = false, updatable = false)
    private Company company;

    @Column(name = Constants.COMPANY_ID_COLUMN)
    private String companyId;

    private String name;

    protected Store() {}

    public Store(String id, Company company, String name) {
        this.id = Objects.requireNonNull(id, "id");
        this.company = Objects.requireNonNull(company, "company");
        this.companyId = company.getId();
        this.name = Objects.requireNonNull(name, "name");
    }

    public String getId() {
        return id;
    }

    public Company getCompany() {
        return company;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public void rename(String newName) {
        this.name = Objects.requireNonNull(newName, "name");
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Store store && id.equals(store.getId());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }
}
