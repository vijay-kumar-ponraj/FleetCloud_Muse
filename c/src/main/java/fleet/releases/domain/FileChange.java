package fleet.releases.domain;

/** What happens to one path from one release to the next. */
public record FileChange(Kind kind, String path) {

    public enum Kind {
        ADD,
        CHANGE,
        REMOVE
    }
}
