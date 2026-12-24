package fleet.releases.service;

import fleet.releases.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.ZoneId;

public record ReleaseStateRequest(
        @NotNull ZoneId timeZone, @NotBlank @Size(max = Constants.MAX_ID_LENGTH) String releaseId) {}
