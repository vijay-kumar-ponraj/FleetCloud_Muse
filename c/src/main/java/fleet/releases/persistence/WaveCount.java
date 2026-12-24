package fleet.releases.persistence;

import fleet.releases.domain.RobotStatus;

public record WaveCount(int wave, RobotStatus status, long robots) {}
