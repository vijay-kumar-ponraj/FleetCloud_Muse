package fleet.releases.service;

import jakarta.validation.constraints.Pattern;
import fleet.releases.Constants;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResultRequest(@NotNull Boolean succeeded, @Size(max = Constants.MAX_ERROR_LENGTH)
                @Pattern(regexp = fleet.common.Constants.STORABLE_PATTERN) String error) {}
