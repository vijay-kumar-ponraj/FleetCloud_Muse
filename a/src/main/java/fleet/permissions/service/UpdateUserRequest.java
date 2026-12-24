package fleet.permissions.service;

import fleet.permissions.Constants;
import jakarta.validation.constraints.Pattern;

/** A field that is absent is left as it is. */
public record UpdateUserRequest(@Pattern(regexp = Constants.ROLE_PATTERN) String role, Boolean active) {}
