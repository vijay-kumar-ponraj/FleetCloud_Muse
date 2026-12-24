package fleet.releases.persistence;

import jakarta.persistence.Embeddable;

@Embeddable
public record ReleaseFileId(String releaseId, String path) {}
