package fleet.releases.persistence;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Objects;

/** One file of a release. */
@Entity
@Table(name = "release_files")
public class StoredFile {

    @EmbeddedId
    private ReleaseFileId id;

    private long size;

    private String sha256;

    protected StoredFile() {}

    public StoredFile(ReleaseFileId id, long size, String sha256) {
        this.id = Objects.requireNonNull(id, "id");
        this.size = size;
        this.sha256 = Objects.requireNonNull(sha256, "sha256");
    }

    public String getPath() {
        return id.path();
    }

    public long getSize() {
        return size;
    }

    public String getSha256() {
        return sha256;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof StoredFile file && id.equals(file.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
