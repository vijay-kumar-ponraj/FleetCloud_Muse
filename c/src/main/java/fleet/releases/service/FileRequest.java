package fleet.releases.service;

import jakarta.validation.constraints.Max;
import fleet.releases.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record FileRequest(
        @NotBlank @Size(max = Constants.MAX_PATH_LENGTH) @Pattern(regexp = Constants.FILE_PATH) String path,
        @NotNull @PositiveOrZero @Max(Constants.MAX_FILE_BYTES) Long size,
        @NotNull @Pattern(regexp = Constants.ReleaseService.SHA256) String sha256) {}
