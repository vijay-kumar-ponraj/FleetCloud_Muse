package fleet.permissions.web;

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
@ContextConfiguration(classes = {WebTestApplication.class, StoreController.class, ApiExceptionHandler.class})
class StoreControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    StoreService service;

    @Test
    void returnsAStoreInSnakeCase() throws Exception {
        when(service.get("st-1")).thenReturn(new StoreResponse("st-1", "co-1", "Main"));

        mvc.perform(get("/api/v1/stores/st-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.company_id").value("co-1"));
    }

    @Test
    void answersForbidden() throws Exception {
        when(service.rename(any(), any())).thenThrow(new ForbiddenException("no"));

        mvc.perform(patch("/api/v1/stores/st-1").contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "x"}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    void answersNoContentAfterADelete() throws Exception {
        mvc.perform(delete("/api/v1/stores/st-1")).andExpect(status().isNoContent());

        verify(service).delete("st-1");
    }

    @Test
    void requiresTheCompanyOfANewStore() throws Exception {
        mvc.perform(post("/api/v1/stores").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "st-9", "name": "x"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.company_id").exists());
    }

    @Test
    void listsAndCreatesStores() throws Exception {
        when(service.list(null, 50)).thenReturn(new CursorPage<>(List.of(), null));
        when(service.create(any())).thenReturn(new StoreResponse("st-9", "co-1", "x"));

        mvc.perform(get("/api/v1/stores")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/stores").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "st-9", "company_id": "co-1", "name": "x"}"""))
                .andExpect(header().string("Location", "/api/v1/stores/st-9"));
    }

    @Test
    void renamesAStore() throws Exception {
        when(service.rename(any(), any())).thenReturn(new StoreResponse("st-1", "co-1", "x"));

        mvc.perform(patch("/api/v1/stores/st-1").contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "x"}"""))
                .andExpect(jsonPath("$.name").value("x"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"two words", "a/b", "..", "-x"})
    void rejectsAnIdThatCannotBePartOfAPath(String value) throws Exception {
        mvc.perform(post("/api/v1/stores").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "%s", "company_id": "co-1", "name": "One"}""".formatted(value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        verifyNoInteractions(service);
    }
}
