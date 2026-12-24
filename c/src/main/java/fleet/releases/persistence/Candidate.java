package fleet.releases.persistence;

import java.time.ZoneId;

/** A robot that does not hold the release, with what the planner needs to know about it. */
public record Candidate(String robotId, String storeId, String companyId, ZoneId timeZone, String releaseId) {}
