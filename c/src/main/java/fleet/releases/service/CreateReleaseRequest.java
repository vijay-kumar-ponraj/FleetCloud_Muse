package fleet.releases.service;

import fleet.releases.Constants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateReleaseRequest(
        @NotNull @Size(max = Constants.MAX_ID_LENGTH) @Pattern(regexp = Constants.ReleaseService.RELEASE_NAME)
                String id,
        @NotEmpty @Size(max = Constants.MAX_FILES) List<@NotNull @Valid FileRequest> files) {}
