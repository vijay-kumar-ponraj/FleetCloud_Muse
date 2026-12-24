package fleet.permissions.web;

import org.junit.jupiter.params.provider.CsvSource;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fleet.app.ApiExceptionHandler;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.NotFoundException;
import fleet.permissions.service.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {WebTestApplication.class, UserController.class, ApiExceptionHandler.class})
class UserControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UserService service;

    @Test
    void rejectsAnUnknownRole() throws Exception {
        mvc.perform(post("/api/v1/users").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "u-9", "role": "owner"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.role").exists());
        verifyNoInteractions(service);
    }

    @Test
    void replacesAssignments() throws Exception {
        mvc.perform(put("/api/v1/users/u-7/assignments").contentType(APPLICATION_JSON)
                        .content("""
                                {"company_ids": [], "store_ids": ["st-1"]}"""))
                .andExpect(status().isNoContent());
    }

    @Test
    void deactivatesAUser() throws Exception {
        when(service.update(any(), any()))
                .thenReturn(new UserResponse("u-7", "company_user", "co-1", false));

        mvc.perform(patch("/api/v1/users/u-7").contentType(APPLICATION_JSON)
                        .content("""
                                {"active": false}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void listsReturnsAndCreatesUsers() throws Exception {
        UserResponse user = new UserResponse("u-7", "company_user", "co-1", true);
        when(service.list(null, 50)).thenReturn(new CursorPage<>(List.of(user), null));
        when(service.get("u-7")).thenReturn(user);
        when(service.create(any())).thenReturn(user);

        mvc.perform(get("/api/v1/users")).andExpect(jsonPath("$.items[0].id").value("u-7"));
        mvc.perform(get("/api/v1/users/u-7")).andExpect(jsonPath("$.company_id").value("co-1"));
        mvc.perform(post("/api/v1/users").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "u-7", "role": "company_user", "company_id": "co-1"}"""))
                .andExpect(header().string("Location", "/api/v1/users/u-7"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"two words", "a/b", "..", "-x"})
    void rejectsAnIdThatCannotBePartOfAPath(String value) throws Exception {
        mvc.perform(post("/api/v1/users").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "%s", "role": "admin"}""".formatted(value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @CsvSource({"company_ids, 1001, 0", "store_ids, 0, 10001"})
    void rejectsMoreAssignmentsThanTheLimit(String field, int companies, int stores) throws Exception {
        String body = "{\"company_ids\": [%s], \"store_ids\": [%s]}".formatted(ids(companies), ids(stores));

        mvc.perform(put("/api/v1/users/u-7/assignments").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());
        verifyNoInteractions(service);
    }

    private static String ids(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> "\"id-" + index + "\"")
                .collect(java.util.stream.Collectors.joining(","));
    }
}
