package fleet.permissions.web;

import org.springframework.security.oauth2.jwt.JwtEncoder;

/** Issues a token for a user id. It exists in the local profile only. */
public class DevLoginController {

    public DevLoginController(JwtEncoder encoder) {}
}
