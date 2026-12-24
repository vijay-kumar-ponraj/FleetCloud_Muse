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
@ContextConfiguration(classes = {WebTestApplication.class, RobotController.class, ApiExceptionHandler.class})
class RobotControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    RobotService service;

    @Test
    void passesTheCursorAndLimit() throws Exception {
        when(service.list("rb-1", 2)).thenReturn(new CursorPage<>(List.of(), null));

        mvc.perform(get("/api/v1/robots").param("cursor", "rb-1").param("limit", "2"))
                .andExpect(status().isOk());

        verify(service).list("rb-1", 2);
    }

    @Test
    void rejectsAnIdThatIsTooLong() throws Exception {
        mvc.perform(get("/api/v1/robots/" + "x".repeat(65))).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void createsARobot() throws Exception {
        when(service.create(any())).thenReturn(new RobotResponse("rb-9", "co-1", "st-1", "s-9"));

        mvc.perform(post("/api/v1/robots").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "rb-9", "store_id": "st-1", "serial": "s-9"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/robots/rb-9"));
    }

    @Test
    void answersNoContentAfterADelete() throws Exception {
        mvc.perform(delete("/api/v1/robots/rb-1")).andExpect(status().isNoContent());
    }

    @Test
    void returnsAndUpdatesARobot() throws Exception {
        when(service.get("rb-1")).thenReturn(new RobotResponse("rb-1", "co-1", "st-1", "s-1"));
        when(service.update(any(), any())).thenReturn(new RobotResponse("rb-1", "co-1", "st-1", "s-2"));

        mvc.perform(get("/api/v1/robots/rb-1")).andExpect(jsonPath("$.store_id").value("st-1"));
        mvc.perform(patch("/api/v1/robots/rb-1").contentType(APPLICATION_JSON)
                        .content("""
                                {"serial": "s-2"}"""))
                .andExpect(jsonPath("$.serial").value("s-2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"two words", "a/b", "..", "-x"})
    void rejectsAnIdThatCannotBePartOfAPath(String value) throws Exception {
        mvc.perform(post("/api/v1/robots").contentType(APPLICATION_JSON)
                        .content("""
                                {"id": "%s", "store_id": "st-1", "serial": "s"}""".formatted(value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "a\\u0000"})
    void rejectsABlankSerialInAChange(String value) throws Exception {
        mvc.perform(patch("/api/v1/robots/rb-1").contentType(APPLICATION_JSON)
                        .content("""
                                {"serial": "%s"}""".formatted(value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.serial").exists());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsAStoreThatIsNotAnIdInAChange(String value) throws Exception {
        mvc.perform(patch("/api/v1/robots/rb-1").contentType(APPLICATION_JSON)
                        .content("""
                                {"store_id": "%s"}""".formatted(value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.store_id").exists());
        verifyNoInteractions(service);
    }
}
