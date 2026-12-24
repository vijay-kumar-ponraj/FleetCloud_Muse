package fleet.common.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

@Entity
@Table(name = "companies")
@FilterDef(
        name = TenantFilter.NAME,
        parameters = @ParamDef(name = TenantFilter.PARAMETER, type = String.class),
        applyToLoadByKey = true)
@Filter(name = TenantFilter.NAME, condition = "id in (:companyIds)")
public class Company {

    @Id
    private String id;

    private String name;

    protected Company() {}

    public Company(String id, String name) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Company company && id.equals(company.getId());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }
}
