package fleet.permissions.web;

import java.util.Map;
import fleet.common.logging.FleetCloudLoggerStore;
import fleet.permissions.Constants;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.Instant;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Issues a token for a user id. It exists in the local profile only. */
@RestController
@Profile("local")
public class DevLoginController {

    private final JwtEncoder encoder;
    private final Clock clock;

    public DevLoginController(JwtEncoder encoder, Clock clock) {
        this.encoder = encoder;
        this.clock = clock;
    }

    @PostMapping("/dev/login")
    public TokenResponse login(@RequestBody @Valid LoginRequest request) {
        FleetCloudLoggerStore.TOKEN_ISSUED.log(Map.of("user_id", request.userId()));
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(request.userId())
                .issuedAt(now)
                .expiresAt(now.plus(Constants.DevLoginController.TOKEN_LIFETIME))
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return new TokenResponse(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue());
    }
}
