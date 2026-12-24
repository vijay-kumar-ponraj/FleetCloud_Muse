package fleet.app;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Without the local profile, tokens come from Cognito and there is no local login. */
@ActiveProfiles(profiles = "test", inheritProfiles = false)
class ProductionSecurityConfigTest extends DatabaseTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder decoder;

    @Test
    void hasNoLocalLogin() throws Exception {
        mvc.perform(post("/dev/login")).andExpect(status().isUnauthorized());
    }

    @Test
    void stillRequiresAToken() throws Exception {
        mvc.perform(get("/api/v1/robots")).andExpect(status().isUnauthorized());
    }
}
