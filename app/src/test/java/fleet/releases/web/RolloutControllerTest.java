package fleet.releases.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fleet.app.ApiExceptionHandler;
import fleet.releases.service.*;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {ReleaseWebTestApplication.class, RolloutController.class, ApiExceptionHandler.class,
        fleet.app.JsonConfiguration.class})
class RolloutControllerTest {

    private static final Instant TIME = Instant.parse("2030-05-02T12:00:00Z");
    private static final RolloutResponse ROLLOUT = new RolloutResponse(7, "r-2", "RUNNING", TIME, List.of());

    @Autowired
    MockMvc mvc;

    @MockitoBean
    RolloutService service;

    @Test
    void createsARolloutAndAnswersWhereItIs() throws Exception {
        when(service.create(any())).thenReturn(ROLLOUT);

        mvc.perform(post("/api/v1/rollouts").contentType(APPLICATION_JSON)
                        .content("""
                                {"release_id": "r-2", "start_at": "2030-05-02T12:00:00Z"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/rollouts/7"))
                .andExpect(jsonPath("$.release_id").value("r-2"));
    }

    @Test
    void rejectsARolloutWithoutAStartTime() throws Exception {
        mvc.perform(post("/api/v1/rollouts").contentType(APPLICATION_JSON)
                        .content("""
                                {"release_id": "r-2"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.start_at").exists());
        verifyNoInteractions(service);
    }

    @Test
    void returnsAndStopsARollout() throws Exception {
        when(service.get(7)).thenReturn(ROLLOUT);
        when(service.stop(7)).thenReturn(ROLLOUT);

        mvc.perform(get("/api/v1/rollouts/7")).andExpect(jsonPath("$.id").value(7));
        mvc.perform(post("/api/v1/rollouts/7/stop")).andExpect(status().isOk());

        verify(service).stop(7);
    }

    @Test
    void listsTheRobotsOfARollout() throws Exception {
        when(service.robots(7, null, 50)).thenReturn(new RolloutRobotPage(List.of(), null));

        mvc.perform(get("/api/v1/rollouts/7/robots")).andExpect(status().isOk());
    }

    @Test
    void listsTheFilesOfARobot() throws Exception {
        when(service.files(7, "rb-1", null, 50)).thenReturn(new DownloadPage(List.of(), null, TIME));

        mvc.perform(get("/api/v1/rollouts/7/robots/rb-1/files"))
                .andExpect(jsonPath("$.closes_at").value("2030-05-02T12:00:00Z"));
    }

    @Test
    void takesTheResultOfARobot() throws Exception {
        when(service.report(7, "rb-1", new ResultRequest(true, null)))
                .thenReturn(new RolloutRobotResponse("rb-1", 1, "SUCCEEDED", null));

        mvc.perform(post("/api/v1/rollouts/7/robots/rb-1/result").contentType(APPLICATION_JSON)
                        .content("""
                                {"succeeded": true}"""))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/rollouts/0",
        "/api/v1/rollouts/seven",
        "/api/v1/rollouts/7/robots?limit=201",
        "/api/v1/rollouts/7/robots/rb-1/files?limit=0",
    })
    void rejectsAnInvalidParameter(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsAResultThatDoesNotSayWhetherItSucceeded() throws Exception {
        mvc.perform(post("/api/v1/rollouts/7/robots/rb-1/result").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"+1000000000-01-01T00:00:00Z", "-000001-01-01T00:00:00Z", "1969-12-31T23:59:59Z"})
    void rejectsAStartTimeOutOfRange(String startAt) throws Exception {
        mvc.perform(post("/api/v1/rollouts").contentType(APPLICATION_JSON)
                        .content("""
                                {"release_id": "r-9", "start_at": "%s"}""".formatted(startAt)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsAControlCharacterInAFailureReason() throws Exception {
        mvc.perform(post("/api/v1/rollouts/1/robots/rb-1/result").contentType(APPLICATION_JSON)
                        .content("""
                                {"succeeded": false, "error": "a\\u0000b"}"""))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void doesNotReadANumberAsASuccess() throws Exception {
        mvc.perform(post("/api/v1/rollouts/1/robots/rb-01/result").contentType(APPLICATION_JSON)
                        .content("""
                                {"succeeded": 7}"""))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
