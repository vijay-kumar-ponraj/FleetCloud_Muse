package fleet.releases.service;

import fleet.releases.Constants;
import fleet.releases.domain.ReleaseDiff;
import fleet.releases.domain.ReleaseFile;
import java.time.Duration;
import java.util.List;

/** How long a robot needs for the content it lacks, at its share of the store uplink. */
final class DownloadTime {

    private DownloadTime() {}

    static Duration of(List<ReleaseFile> held, List<ReleaseFile> wanted) {
        long bits = ReleaseDiff.bytesToSend(held, wanted) * Constants.ReleaseService.BITS_PER_BYTE;
        return Duration.ofSeconds(Math.ceilDiv(bits, Constants.ReleaseService.DOWNLOAD_BITS_PER_SECOND));
    }
}
