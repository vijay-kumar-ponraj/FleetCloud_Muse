package fleet.releases.persistence;

import jakarta.persistence.Embeddable;

@Embeddable
public record MemberId(long rolloutId, String robotId) {}
