package fleet.releases.service;

import java.time.Instant;
import java.util.List;

/** Files a robot has to download. It must stop when the window closes, and resume the next night. */
public record DownloadPage(List<FileResponse> items, String nextCursor, Instant closesAt) {}
