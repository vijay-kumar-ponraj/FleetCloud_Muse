package fleet.releases.service;

import fleet.releases.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateRolloutRequest(
        @NotBlank @Size(max = Constants.MAX_ID_LENGTH) String releaseId, @NotNull Instant startAt) {}
