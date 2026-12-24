package fleet.releases.domain;

import fleet.releases.Constants;

/** A rollout stops when more than 5 percent of a wave fails and at least 2 robots have failed. */
public final class StopRule {

    private StopRule() {}

    public static boolean stops(long failed, long waveSize) {
        return failed >= Constants.StopRule.MINIMUM_FAILURES
                && failed * Constants.RolloutPlanner.WHOLE_PERCENT > waveSize * Constants.StopRule.PERCENT;
    }
}
