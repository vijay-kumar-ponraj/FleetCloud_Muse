package fleet.releases.service;

import jakarta.validation.constraints.Pattern;
import fleet.releases.domain.StartTimes;
import jakarta.validation.constraints.AssertTrue;
import fleet.releases.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateRolloutRequest(
        @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.ID_PATTERN) String releaseId, @NotNull Instant startAt) {

    @AssertTrue(message = Constants.StartTimes.OUT_OF_RANGE)
    boolean isStartAtSupported() {
        return startAt == null || StartTimes.isSupported(startAt);
    }
}
