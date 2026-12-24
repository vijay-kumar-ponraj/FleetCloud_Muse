package fleet.common.persistence;

import fleet.common.Constants;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Objects;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

@Entity
@Table(name = "companies")
@FilterDef(
        name = Constants.TenantFilter.NAME,
        parameters = @ParamDef(name = Constants.TenantFilter.PARAMETER, type = String.class),
        applyToLoadByKey = true)
@Filter(name = Constants.TenantFilter.NAME, condition = Constants.TenantFilter.ID_CONDITION)
public class Company {

    @Id
    private String id;

    @Version
    private long version;

    private String name;

    protected Company() {}

    public Company(String id, String name) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        if (id.isBlank()) {
            throw new IllegalArgumentException(Constants.BLANK_ID_MESSAGE);
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void rename(String newName) {
        this.name = Objects.requireNonNull(newName, "name");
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
