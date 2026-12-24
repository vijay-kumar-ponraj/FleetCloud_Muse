package fleet.permissions.service;

import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateStoreRequest(
        @NotBlank @Size(max = Constants.MAX_ID_LENGTH) String id,
        @NotBlank @Size(max = Constants.MAX_ID_LENGTH) String companyId,
        @NotBlank @Size(max = Constants.MAX_NAME_LENGTH) String name) {}
