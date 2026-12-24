package fleet.health.domain;

import java.time.ZoneId;
import java.util.List;

/** Who hears about a robot, and when its store is under maintenance. */
public record AlertRoute(String accountManagerId, ZoneId zone, List<MaintenanceWindow> windows) {}
