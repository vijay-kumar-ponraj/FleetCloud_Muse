package fleet.permissions.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param dataFolder the folder that holds the data pack
 * @param ownerDatasource the database owner, which only the data loader uses
 */
@Validated
@ConfigurationProperties("fleet")
public record FleetProperties(@NotNull Path dataFolder, @NotNull @Valid Owner ownerDatasource) {

    public record Owner(@NotBlank String url, @NotBlank String username) {}
}
