package fleet.releases.service;

import java.util.List;

/** One page of the robots of a rollout. The next cursor is null on the last page. */
public record RolloutRobotPage(List<RolloutRobotResponse> items, String nextCursor) {}
