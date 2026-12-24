package fleet.permissions.web;

import jakarta.validation.constraints.Pattern;
import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.ID_PATTERN) String userId) {}
