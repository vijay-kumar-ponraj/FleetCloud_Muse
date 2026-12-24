package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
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

    @ParameterizedTest
    @ValueSource(strings = {
        "GET /api/v1/companies", "GET /api/v1/companies/co-1", "POST /api/v1/companies",
        "PATCH /api/v1/companies/co-1", "GET /api/v1/stores", "GET /api/v1/stores/st-1",
        "POST /api/v1/stores", "PATCH /api/v1/stores/st-1", "DELETE /api/v1/stores/st-1",
        "GET /api/v1/robots/rb-1", "POST /api/v1/robots", "PATCH /api/v1/robots/rb-1",
        "DELETE /api/v1/robots/rb-1", "GET /api/v1/users", "GET /api/v1/users/u-cu",
        "POST /api/v1/users", "PATCH /api/v1/users/u-cu", "PUT /api/v1/users/u-cu/assignments"
    })
    void requiresATokenOnEveryEndpoint(String endpoint) throws Exception {
        String[] parts = endpoint.split(" ");

        mvc.perform(request(HttpMethod.valueOf(parts[0]), parts[1])).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "GET    | /api/v1/companies/co-2          |",
        "PATCH  | /api/v1/companies/co-2          | {\"name\": \"x\"}",
        "GET    | /api/v1/stores/st-3             |",
        "PATCH  | /api/v1/stores/st-3             | {\"name\": \"x\"}",
        "DELETE | /api/v1/stores/st-3             |",
        "POST   | /api/v1/stores                  | {\"id\": \"st-9\", \"company_id\": \"co-2\", \"name\": \"x\"}",
        "PATCH  | /api/v1/robots/rb-3             | {\"serial\": \"x\"}",
        "DELETE | /api/v1/robots/rb-3             |",
        "POST   | /api/v1/robots                  | {\"id\": \"rb-9\", \"store_id\": \"st-3\", \"serial\": \"x\"}",
        "GET    | /api/v1/users/u-am-store        |",
        "POST   | /api/v1/users                   | {\"id\": \"u-9\", \"role\": \"company_user\", \"company_id\": \"co-2\"}"
    })
    void answersNotFoundForAnotherCompany(String method, String path, String body) throws Exception {
        MockHttpServletRequestBuilder call = request(HttpMethod.valueOf(method), path);
        if (body != null) {
            call.contentType(APPLICATION_JSON).content(body);
        }

        mvc.perform(as("u-ca", call)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource({"companies, 2", "stores, 3", "robots, 3", "users, 6"})
    void walksEveryRecordOfAListExactlyOnce(String list, int records) throws Exception {
        List<String> ids = new ArrayList<>();
        String cursor = null;
        do {
            MockHttpServletRequestBuilder page = get("/api/v1/" + list).param("limit", "1");
            if (cursor != null) {
                page.param("cursor", cursor);
            }
            String body = mvc.perform(as("u-admin", page)).andReturn().getResponse().getContentAsString();
            ids.addAll(JsonPath.<List<String>>read(body, "$.items[*].id"));
            cursor = JsonPath.read(body, "$.next_cursor");
        } while (cursor != null);

        assertThat(ids).hasSize(records).doesNotHaveDuplicates().isSorted();
    }

    @Test
    void answersAProblemForACursorThatItDidNotIssue() throws Exception {
        mvc.perform(as("u-admin", get("/api/v1/robots").param("cursor", "rb-1")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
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
