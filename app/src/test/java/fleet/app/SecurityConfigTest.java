package fleet.app;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class SecurityConfigTest extends DatabaseTest {

    @Autowired
    MockMvc mvc;

    @Test
    void answersAProblemWithoutAToken() throws Exception {
        mvc.perform(get("/api/v1/releases/r-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.request_id").exists());
    }

    @Test
    void refusesAnInactiveUser() throws Exception {
        mvc.perform(as("u-gone", get("/api/v1/releases/r-1"))).andExpect(status().isUnauthorized());
    }

    @Test
    void refusesAPathWithoutARule() throws Exception {
        mvc.perform(as("u-admin", get("/internal"))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"companies", "stores", "robots", "users"})
    void servesNoManagementEndpoint(String resource) throws Exception {
        mvc.perform(as("u-admin", get("/api/v1/" + resource))).andExpect(status().isNotFound());
    }

    private MockHttpServletRequestBuilder as(String user, MockHttpServletRequestBuilder request) throws Exception {
        String body = mvc.perform(post("/dev/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"user_id\": \"" + user + "\"}"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return request.header("Authorization", "Bearer " + JsonPath.<String>read(body, "$.token"));
    }
}
