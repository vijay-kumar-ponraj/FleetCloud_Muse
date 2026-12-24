package fleet.health.domain;

import java.time.Instant;

public record Alert(String robotId, String recipientId, Instant at) {}
