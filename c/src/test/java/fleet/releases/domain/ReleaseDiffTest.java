package fleet.releases.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ReleaseDiffTest {

    private static final List<ReleaseFile> OLD =
            List.of(file("same", 10, "a"), file("edited", 20, "b"), file("gone", 30, "c"), file("moved/old", 40, "d"));
    private static final List<ReleaseFile> NEW =
            List.of(file("same", 10, "a"), file("edited", 25, "e"), file("fresh", 50, "f"), file("moved/new", 40, "d"));

    @Test
    void listsAddedChangedAndRemovedPathsSortedByPath() {
        assertThat(ReleaseDiff.between(OLD, NEW)).containsExactly(
                new FileChange(FileChange.Kind.CHANGE, "edited"),
                new FileChange(FileChange.Kind.ADD, "fresh"),
                new FileChange(FileChange.Kind.REMOVE, "gone"),
                new FileChange(FileChange.Kind.ADD, "moved/new"),
                new FileChange(FileChange.Kind.REMOVE, "moved/old"));
    }

    @Test
    void findsNoChangeBetweenEqualReleases() {
        assertThat(ReleaseDiff.between(OLD, OLD)).isEmpty();
    }

    @Test
    void sendsOnlyTheContentTheRobotDoesNotHoldAndSendsItOnce() {
        List<ReleaseFile> twice = List.of(file("fresh", 50, "f"), file("copy", 50, "f"), file("moved", 40, "d"));

        assertThat(ReleaseDiff.bytesToSend(OLD, NEW)).isEqualTo(75);
        assertThat(ReleaseDiff.bytesToSend(OLD, twice)).isEqualTo(50);
    }

    private static ReleaseFile file(String path, long size, String hash) {
        return new ReleaseFile(path, size, hash);
    }
}
