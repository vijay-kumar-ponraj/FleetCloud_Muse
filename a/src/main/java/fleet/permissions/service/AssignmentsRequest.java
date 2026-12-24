package fleet.permissions.service;

import jakarta.validation.constraints.Pattern;
import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record AssignmentsRequest(
        @NotNull @Size(max = Constants.MAX_ASSIGNED_COMPANIES) Set<@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.ID_PATTERN) String> companyIds,
        @NotNull @Size(max = Constants.MAX_ASSIGNED_STORES) Set<@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.ID_PATTERN) String> storeIds) {}
