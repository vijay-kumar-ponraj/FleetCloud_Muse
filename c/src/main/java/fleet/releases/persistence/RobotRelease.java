package fleet.releases.persistence;

import fleet.common.Constants;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.ZoneId;
import java.util.Objects;
import org.hibernate.annotations.Filter;

/** The release that a robot holds, and the time zone of its store. */
@Entity
@Table(name = "robot_releases")
@Filter(name = Constants.TenantFilter.NAME, condition = Constants.TenantFilter.COMPANY_ID_CONDITION)
public class RobotRelease {

    @Id
    private String robotId;

    @Column(name = Constants.COMPANY_ID_COLUMN)
    private String companyId;

    private ZoneId timeZone;

    private String releaseId;

    protected RobotRelease() {}

    public RobotRelease(String robotId, String companyId, ZoneId timeZone, String releaseId) {
        this.robotId = Objects.requireNonNull(robotId, "robotId");
        this.companyId = Objects.requireNonNull(companyId, "companyId");
        change(timeZone, releaseId);
    }

    public void change(ZoneId zone, String release) {
        this.timeZone = Objects.requireNonNull(zone, "timeZone");
        this.releaseId = Objects.requireNonNull(release, "releaseId");
    }

    public ZoneId getTimeZone() {
        return timeZone;
    }

    public String getReleaseId() {
        return releaseId;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof RobotRelease state && robotId.equals(state.robotId);
    }

    @Override
    public int hashCode() {
        return robotId.hashCode();
    }
}
