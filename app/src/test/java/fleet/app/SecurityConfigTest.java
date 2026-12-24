package fleet.app;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class SecurityConfigTest extends DatabaseTest {

    @Autowired
    MockMvc mvc;

    @Test
    void answersAProblemWithoutAToken() throws Exception {
        mvc.perform(get("/api/v1/robots"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.request_id").exists());
    }

    @Test
    void refusesAnInactiveUser() throws Exception {
        mvc.perform(as("u-gone", get("/api/v1/robots"))).andExpect(status().isUnauthorized());
    }

    @Test
    void listsOnlyTheRobotsOfTheCaller() throws Exception {
        mvc.perform(as("u-cu", get("/api/v1/robots")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value("rb-1"));
    }

    @Test
    void hidesAnotherCompany() throws Exception {
        mvc.perform(as("u-ca", get("/api/v1/robots/rb-3"))).andExpect(status().isNotFound());
        mvc.perform(as("u-ca", get("/api/v1/companies/co-2"))).andExpect(status().isNotFound());
    }

    @Test
    void forbidsAWriteOnAReadableRecord() throws Exception {
        mvc.perform(as("u-cu", patch("/api/v1/stores/st-1"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "x"}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    void stopsADeactivatedUserAtOnceOnTheSameInstance() throws Exception {
        mvc.perform(as("u-cu", get("/api/v1/robots"))).andExpect(status().isOk());

        mvc.perform(as("u-ca", patch("/api/v1/users/u-cu"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"active": false}"""))
                .andExpect(status().isOk());

        mvc.perform(as("u-cu", get("/api/v1/robots"))).andExpect(status().isUnauthorized());
    }

    @Test
    void refusesAPathWithoutARule() throws Exception {
        mvc.perform(as("u-admin", get("/internal"))).andExpect(status().isForbidden());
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
