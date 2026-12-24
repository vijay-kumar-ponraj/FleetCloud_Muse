package fleet.permissions.web;

import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Size(max = Constants.MAX_ID_LENGTH) String userId) {}
