package fleet.permissions.service;

import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameRequest(@NotBlank @Size(max = Constants.MAX_NAME_LENGTH) String name) {}
