package fleet.health.service;

import jakarta.validation.constraints.NotNull;
import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** The part of the {@code fleet} settings that fleet health reads. */
@Validated
@ConfigurationProperties("fleet")
public record FleetHealthProperties(@NotNull Path dataFolder) {}
