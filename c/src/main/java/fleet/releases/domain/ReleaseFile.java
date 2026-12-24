package fleet.releases.domain;

public record ReleaseFile(String path, long size, String sha256) {}
