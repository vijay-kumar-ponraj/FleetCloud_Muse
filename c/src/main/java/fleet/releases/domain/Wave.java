package fleet.releases.domain;

import java.time.Instant;
import java.util.List;

public record Wave(int wave, Instant startsAt, List<String> robots) {}
