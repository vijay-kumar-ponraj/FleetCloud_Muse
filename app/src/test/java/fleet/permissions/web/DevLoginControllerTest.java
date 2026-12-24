package fleet.permissions.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fleet.app.ApiExceptionHandler;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest
@ActiveProfiles("local")
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(
        classes = {WebTestApplication.class, DevLoginController.class, ApiExceptionHandler.class})
class DevLoginControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtEncoder encoder;

    @MockitoBean
    Clock clock;

    @Test
    void returnsATokenForAUserId() throws Exception {
        when(clock.instant()).thenReturn(Instant.EPOCH);
        when(encoder.encode(any()))
                .thenReturn(new Jwt("signed", Instant.EPOCH, Instant.MAX, Map.of("alg", "RS256"),
                        Map.of("sub", "u-1")));

        mvc.perform(post("/dev/login").contentType(APPLICATION_JSON)
                        .content("""
                                {"user_id": "u-1"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("signed"));
    }

    @Test
    void requiresAUserId() throws Exception {
        mvc.perform(post("/dev/login").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAUserIdThatIsNotAnId() throws Exception {
        mvc.perform(post("/dev/login").contentType(APPLICATION_JSON)
                        .content("""
                                {"user_id": "u\\u0000"}"""))
                .andExpect(status().isBadRequest());
    }
}
