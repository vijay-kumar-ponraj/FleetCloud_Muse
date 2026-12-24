package fleet.releases.persistence;

import fleet.releases.domain.RolloutStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "rollouts")
public class Rollout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String releaseId;

    @Enumerated(EnumType.STRING)
    private RolloutStatus status;

    private Instant startAt;

    protected Rollout() {}

    public Rollout(String releaseId, Instant startAt) {
        this.releaseId = Objects.requireNonNull(releaseId, "releaseId");
        this.startAt = Objects.requireNonNull(startAt, "startAt");
        this.status = RolloutStatus.RUNNING;
    }

    public Long getId() {
        return id;
    }

    public String getReleaseId() {
        return releaseId;
    }

    public RolloutStatus getStatus() {
        return status;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public void stop() {
        this.status = RolloutStatus.STOPPED;
    }

    public void complete() {
        this.status = RolloutStatus.COMPLETED;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Rollout rollout && id != null && id.equals(rollout.getId());
    }

    @Override
    public int hashCode() {
        return Rollout.class.hashCode();
    }
}
