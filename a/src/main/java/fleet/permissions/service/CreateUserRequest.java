package fleet.permissions.service;

import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Size(max = Constants.MAX_ID_LENGTH) String id,
        @NotNull @Pattern(regexp = Constants.ROLE_PATTERN) String role,
        @Size(min = Constants.MIN_ID_LENGTH, max = Constants.MAX_ID_LENGTH) String companyId) {}
