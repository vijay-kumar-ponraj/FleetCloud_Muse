package fleet.releases.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
@ContextConfiguration(classes = {ReleaseWebTestApplication.class, ReleaseController.class, ApiExceptionHandler.class})
class ReleaseControllerTest {

    private static final String HASH = "a".repeat(64);

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ReleaseRegistry registry;

    @Test
    void createsAReleaseAndAnswersWhereItIs() throws Exception {
        when(registry.create(any())).thenReturn(new ReleaseResponse("r-9", 1));
        String body = """
                {"id": "r-9", "files": [{"path": "a", "size": 1, "sha256": "%s"}]}""".formatted(HASH);

        mvc.perform(post("/api/v1/releases").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/releases/r-9"))
                .andExpect(jsonPath("$.file_count").value(1));
    }

    @Test
    void returnsARelease() throws Exception {
        when(registry.get("r-9")).thenReturn(new ReleaseResponse("r-9", 2));

        mvc.perform(get("/api/v1/releases/r-9")).andExpect(jsonPath("$.id").value("r-9"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        """
        {"id": "../x", "files": [{"path": "a", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": []}""",
        """
        {"id": "r-9", "files": [{"path": "", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a", "size": -1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a", "size": 1, "sha256": "xyz"}]}""",
        """
        {"id": "r-9", "files": [{"path": "../x", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "/etc/passwd", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a//b", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a/./b", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a/..", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a/", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a\\\\b", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a\\u0000", "size": 1, "sha256": "HASH"}]}""",
        """
        {"id": "r-9", "files": [{"path": "a", "size": 9223372036854775807, "sha256": "HASH"}]}""",
    })
    void rejectsAnInvalidRelease(String body) throws Exception {
        mvc.perform(post("/api/v1/releases").contentType(APPLICATION_JSON).content(body.replace("HASH", HASH)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(registry);
    }

    @Test
    void registersWhatARobotHas() throws Exception {
        mvc.perform(put("/api/v1/robots/rb-1/release-state").contentType(APPLICATION_JSON)
                        .content("""
                                {"time_zone": "Asia/Tokyo", "release_id": "r-1"}"""))
                .andExpect(status().isNoContent());

        verify(registry).setReleaseState("rb-1", new ReleaseStateRequest(ZoneId.of("Asia/Tokyo"), "r-1"));
    }

    @Test
    void rejectsAnUnknownTimeZone() throws Exception {
        mvc.perform(put("/api/v1/robots/rb-1/release-state").contentType(APPLICATION_JSON)
                        .content("""
                                {"time_zone": "Mars/Base", "release_id": "r-1"}"""))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(registry);
    }

    @Test
    void rejectsAReleaseLargerThanTheTotalLimit() throws Exception {
        String file = "{\"path\": \"%s\", \"size\": 8000000000, \"sha256\": \"" + HASH + "\"}";
        String body = "{\"id\": \"r-9\", \"files\": [%s, %s, %s]}"
                .formatted(file.formatted("a"), file.formatted("b"), file.formatted("c"));

        mvc.perform(post("/api/v1/releases").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(registry);
    }

    @Test
    void namesAMissingFileList() throws Exception {
        mvc.perform(post("/api/v1/releases").contentType(APPLICATION_JSON).content("{\"id\": \"r-9\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.files").exists());
    }
}
