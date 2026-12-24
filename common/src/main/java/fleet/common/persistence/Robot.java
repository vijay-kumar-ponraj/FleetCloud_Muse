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
@Table(name = "robots")
@Filter(name = Constants.TenantFilter.NAME, condition = Constants.TenantFilter.COMPANY_ID_CONDITION)
public class Robot {

    @Id
    private String id;

    @Version
    private long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id")
    private Store store;

    /** Copied from the store, so that tenant rules need no join. */
    @Column(name = Constants.COMPANY_ID_COLUMN)
    private String companyId;

    private String serial;

    protected Robot() {}

    public Robot(String id, Store store, String serial) {
        this.id = Objects.requireNonNull(id, "id");
        this.store = Objects.requireNonNull(store, "store");
        this.companyId = store.getCompanyId();
        this.serial = Objects.requireNonNull(serial, "serial");
    }

    public String getId() {
        return id;
    }

    public Store getStore() {
        return store;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getSerial() {
        return serial;
    }

    public void changeSerial(String newSerial) {
        this.serial = Objects.requireNonNull(newSerial, "serial");
    }

    /** Moves the robot to another store, and takes the company of that store. */
    public void moveTo(Store newStore) {
        this.store = Objects.requireNonNull(newStore, "store");
        this.companyId = newStore.getCompanyId();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Robot robot && id.equals(robot.getId());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }
}
