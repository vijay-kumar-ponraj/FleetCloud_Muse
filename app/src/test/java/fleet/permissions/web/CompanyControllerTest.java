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
@ContextConfiguration(classes = {WebTestApplication.class, CompanyController.class, ApiExceptionHandler.class})
class CompanyControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    CompanyService service;

    @Test
    void listsCompaniesWithTheDefaultLimit() throws Exception {
        when(service.list(null, 50))
                .thenReturn(new CursorPage<>(List.of(new CompanyResponse("co-1", "One")), "co-1"));

        mvc.perform(get("/api/v1/companies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("co-1"))
                .andExpect(jsonPath("$.next_cursor").value("co-1"));
    }

    @Test
    void rejectsALimitAboveTheMaximum() throws Exception {
        mvc.perform(get("/api/v1/companies").param("limit", "201"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
        verifyNoInteractions(service);
    }

    @Test
    void answersCreatedWithALocation() throws Exception {
        when(service.create(any())).thenReturn(new CompanyResponse("co-1", "One"));

        mvc.perform(post("/api/v1/companies").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "co-1", "name": "One"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/companies/co-1"));
    }

    @Test
    void namesEachInvalidField() throws Exception {
        mvc.perform(post("/api/v1/companies").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "co-1", "name": " "}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsAnUnknownField() throws Exception {
        mvc.perform(patch("/api/v1/companies/co-1").contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "x", "colour": "red"}"""))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void answersNotFoundAsAProblem() throws Exception {
        when(service.get("co-9")).thenThrow(new NotFoundException("No such record"));

        mvc.perform(get("/api/v1/companies/co-9"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    void returnsAndRenamesACompany() throws Exception {
        when(service.get("co-1")).thenReturn(new CompanyResponse("co-1", "One"));
        when(service.rename(any(), any())).thenReturn(new CompanyResponse("co-1", "Uno"));

        mvc.perform(get("/api/v1/companies/co-1")).andExpect(jsonPath("$.name").value("One"));
        mvc.perform(patch("/api/v1/companies/co-1").contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "Uno"}"""))
                .andExpect(jsonPath("$.name").value("Uno"));
    }

    @Test
    void namesAnInvalidBodyFieldOnAPathWithAConstraint() throws Exception {
        mvc.perform(patch("/api/v1/companies/co-1").contentType(APPLICATION_JSON)
                        .content("""
                                {"name": ""}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @ParameterizedTest
    @ValueSource(strings = {"two words", "a/b", "..", "-x"})
    void rejectsAnIdThatCannotBePartOfAPath(String value) throws Exception {
        mvc.perform(post("/api/v1/companies").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "%s", "name": "One"}""".formatted(value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"a\\u0000b", "a\\u0007"})
    void rejectsAControlCharacterInAName(String value) throws Exception {
        mvc.perform(post("/api/v1/companies").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "co-1", "name": "%s"}""".formatted(value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        verifyNoInteractions(service);
    }
}
