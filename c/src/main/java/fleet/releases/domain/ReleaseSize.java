package fleet.releases.domain;

import fleet.releases.Constants;
import java.util.Objects;
import java.util.stream.Stream;

/** Whether the files of a release are within the total limit. */
public final class ReleaseSize {

    private ReleaseSize() {}

    public static boolean isWithinLimit(Stream<Long> sizes) {
        // A size out of range is reported on its own field. Clamping it keeps the sum from overflowing.
        return sizes.filter(Objects::nonNull)
                        .mapToLong(size -> Math.clamp(size, 0, Constants.MAX_FILE_BYTES))
                        .sum()
                <= Constants.MAX_RELEASE_BYTES;
    }
}
