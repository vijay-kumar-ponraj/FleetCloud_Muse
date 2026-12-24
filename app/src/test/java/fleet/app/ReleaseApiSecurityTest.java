package fleet.app;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;

/** Every release and rollout endpoint needs a token, and is for admins only. */
class ReleaseApiSecurityTest extends DatabaseTest {

    @Autowired
    MockMvc mvc;

    @ParameterizedTest
    @CsvSource({
        "POST, /api/v1/releases",
        "GET, /api/v1/releases/r-1",
        "PUT, /api/v1/robots/rb-1/release-state",
        "POST, /api/v1/rollouts",
        "GET, /api/v1/rollouts/1",
        "POST, /api/v1/rollouts/1/stop",
        "GET, /api/v1/rollouts/1/robots",
        "GET, /api/v1/rollouts/1/robots/rb-1/files",
        "POST, /api/v1/rollouts/1/robots/rb-1/result",
    })
    void needsAToken(String method, String path) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({
        "GET, /api/v1/releases/r-1",
        "GET, /api/v1/rollouts/1",
        "POST, /api/v1/rollouts/1/stop",
        "GET, /api/v1/rollouts/1/robots",
        "GET, /api/v1/rollouts/1/robots/rb-1/files",
    })
    void isNotFoundForACompanyAdmin(String method, String path) throws Exception {
        String body = mvc.perform(post("/dev/login").contentType(APPLICATION_JSON).content("""
                        {"user_id": "u-ca"}"""))
                .andReturn()
                .getResponse()
                .getContentAsString();

        mvc.perform(request(HttpMethod.valueOf(method), path)
                        .header("Authorization", "Bearer " + JsonPath.<String>read(body, "$.token")))
                .andExpect(status().isNotFound());
    }

    @Test
    void forbidsACompanyAdminToStartARollout() throws Exception {
        String body = mvc.perform(post("/dev/login").contentType(APPLICATION_JSON).content("""
                        {"user_id": "u-ca"}"""))
                .andReturn()
                .getResponse()
                .getContentAsString();

        mvc.perform(post("/api/v1/rollouts")
                        .header("Authorization", "Bearer " + JsonPath.<String>read(body, "$.token"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"release_id": "r-1", "start_at": "2026-01-01T00:00:00Z"}"""))
                .andExpect(status().isForbidden());
    }
}
