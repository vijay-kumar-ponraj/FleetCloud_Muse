package fleet.releases.domain;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Compares the file lists of two releases. */
public final class ReleaseDiff {

    private ReleaseDiff() {}

    /** The changes by path, sorted by path. A file has changed when its hash differs. */
    public static List<FileChange> between(Collection<ReleaseFile> before, Collection<ReleaseFile> after) {
        Map<String, ReleaseFile> old = byPath(before);
        Map<String, ReleaseFile> current = byPath(after);
        Stream<FileChange> added = current.keySet().stream()
                .filter(path -> !old.containsKey(path))
                .map(path -> new FileChange(FileChange.Kind.ADD, path));
        Stream<FileChange> changed = current.values().stream()
                .filter(file -> old.containsKey(file.path())
                        && !old.get(file.path()).sha256().equals(file.sha256()))
                .map(file -> new FileChange(FileChange.Kind.CHANGE, file.path()));
        Stream<FileChange> removed = old.keySet().stream()
                .filter(path -> !current.containsKey(path))
                .map(path -> new FileChange(FileChange.Kind.REMOVE, path));
        return Stream.of(added, changed, removed)
                .flatMap(Function.identity())
                .sorted(Comparator.comparing(FileChange::path))
                .toList();
    }

    /**
     * The bytes a robot has to download. Content it already holds is copied on the robot, and content
     * that several paths share is downloaded once.
     */
    public static long bytesToSend(Collection<ReleaseFile> held, Collection<ReleaseFile> wanted) {
        Set<String> hashes = held.stream().map(ReleaseFile::sha256).collect(Collectors.toSet());
        return wanted.stream()
                .filter(file -> !hashes.contains(file.sha256()))
                .collect(Collectors.toMap(ReleaseFile::sha256, ReleaseFile::size, (first, second) -> first))
                .values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();
    }

    private static Map<String, ReleaseFile> byPath(Collection<ReleaseFile> files) {
        return files.stream().collect(Collectors.toMap(ReleaseFile::path, Function.identity()));
    }
}
