package fleet.releases.persistence;

import fleet.common.Constants;
import fleet.releases.domain.RobotStatus;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import org.hibernate.annotations.Filter;

/** One robot of a rollout. */
@Entity
@Table(name = "rollout_robots")
@Filter(name = Constants.TenantFilter.NAME, condition = Constants.TenantFilter.COMPANY_ID_CONDITION)
public class RolloutMember {

    @EmbeddedId
    private MemberId id;

    @Column(name = Constants.COMPANY_ID_COLUMN)
    private String companyId;

    private int wave;

    @Enumerated(EnumType.STRING)
    private RobotStatus status;

    private String error;

    protected RolloutMember() {}

    public RolloutMember(MemberId id, String companyId, int wave) {
        this.id = Objects.requireNonNull(id, "id");
        this.companyId = Objects.requireNonNull(companyId, "companyId");
        this.wave = wave;
        this.status = RobotStatus.PENDING;
    }

    public String getRobotId() {
        return id.robotId();
    }

    public int getWave() {
        return wave;
    }

    public RobotStatus getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public void finish(RobotStatus outcome, String reason) {
        this.status = Objects.requireNonNull(outcome, "outcome");
        this.error = reason;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof RolloutMember member && id.equals(member.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
