package fleet.releases.service;

import java.util.Objects;
import fleet.releases.domain.ReleaseSize;
import jakarta.validation.constraints.AssertTrue;
import fleet.releases.Constants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateReleaseRequest(
        @NotNull @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = Constants.ReleaseService.RELEASE_NAME)
                String id,
        @NotEmpty @Size(max = Constants.MAX_FILES) List<@NotNull @Valid FileRequest> files) {

    @AssertTrue(message = Constants.RELEASE_TOO_LARGE)
    boolean isTotalSizeWithinLimit() {
        return files == null
                || ReleaseSize.isWithinLimit(files.stream().filter(Objects::nonNull).map(FileRequest::size));
    }
}
