package fleet.releases.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

@Entity
@Table(name = "releases")
public class Release {

    @Id
    private String id;

    private int fileCount;

    protected Release() {}

    public Release(String id, int fileCount) {
        this.id = Objects.requireNonNull(id, "id");
        this.fileCount = fileCount;
    }

    public String getId() {
        return id;
    }

    public int getFileCount() {
        return fileCount;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Release release && id.equals(release.getId());
    }

    @Override
    public int hashCode() {
        return getId().hashCode();
    }
}
