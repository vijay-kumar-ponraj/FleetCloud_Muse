package fleet.releases.domain;

import java.time.Duration;
import java.time.ZoneId;

/** A robot that needs the release, and the time its download takes. */
public record PlannedRobot(String id, String storeId, ZoneId zone, Duration download) {}
