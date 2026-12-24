package fleet.permissions.service;

import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record AssignmentsRequest(
        @NotNull Set<@NotBlank @Size(max = Constants.MAX_ID_LENGTH) String> companyIds,
        @NotNull Set<@NotBlank @Size(max = Constants.MAX_ID_LENGTH) String> storeIds) {}
