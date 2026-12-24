package fleet.releases.service;

import fleet.releases.Constants;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResultRequest(@NotNull Boolean succeeded, @Size(max = Constants.MAX_ERROR_LENGTH) String error) {}
