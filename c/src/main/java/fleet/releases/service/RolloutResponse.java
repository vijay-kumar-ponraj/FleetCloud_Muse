package fleet.releases.service;

import java.time.Instant;
import java.util.List;

public record RolloutResponse(long id, String releaseId, String status, Instant startAt, List<WaveResponse> waves) {}
