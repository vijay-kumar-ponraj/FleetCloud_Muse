package fleet.common.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Objects;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "stores")
@Filter(name = TenantFilter.NAME, condition = "company_id in (:companyIds)")
public class Store {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", insertable = false, updatable = false)
    private Company company;

    @Column(name = "company_id")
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

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Store store && id.equals(store.getId());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }
}
