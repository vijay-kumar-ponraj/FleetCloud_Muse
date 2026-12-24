package fleet.releases.service;

public record RolloutRobotResponse(String robotId, int wave, String status, String error) {}
