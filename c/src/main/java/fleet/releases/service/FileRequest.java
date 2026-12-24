package fleet.releases.service;

import fleet.releases.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record FileRequest(
        @NotBlank @Size(max = Constants.MAX_PATH_LENGTH) String path,
        @NotNull @PositiveOrZero Long size,
        @NotNull @Pattern(regexp = Constants.ReleaseService.SHA256) String sha256) {}
