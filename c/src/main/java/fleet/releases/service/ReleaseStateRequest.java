package fleet.releases.service;

import jakarta.validation.constraints.Pattern;
import fleet.releases.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.ZoneId;

public record ReleaseStateRequest(
        @NotNull ZoneId timeZone, @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.ID_PATTERN) String releaseId) {}
