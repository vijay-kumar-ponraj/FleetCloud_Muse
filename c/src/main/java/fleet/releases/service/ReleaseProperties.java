package fleet.releases.service;

import jakarta.validation.constraints.NotNull;
import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** The part of the {@code fleet} settings that releases read. */
@Validated
@ConfigurationProperties("fleet")
public record ReleaseProperties(@NotNull Path dataFolder) {}
