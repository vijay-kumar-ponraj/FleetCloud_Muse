package fleet.permissions.service;

import jakarta.validation.constraints.Pattern;
import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameRequest(@NotBlank @Size(max = fleet.common.Constants.MAX_NAME_LENGTH) @Pattern(regexp = fleet.common.Constants.LINE_PATTERN) String name) {}
