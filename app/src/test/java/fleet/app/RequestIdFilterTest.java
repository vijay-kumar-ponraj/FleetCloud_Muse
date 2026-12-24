package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fleet.common.logging.CapturedLogs;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/robots");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final CapturedLogs logs = new CapturedLogs();

    @AfterEach
    void stopRecording() {
        logs.close();
    }

    @Test
    void logsOneLineForARequestWithoutItsQuery() throws Exception {
        request.setQueryString("cursor=secret");
        request.setAttribute("fleet.user_id", "u-1");

        filter.doFilter(request, response, answering(200));

        assertThat(logs.lines()).hasSize(1);
        assertThat(logs.lines().getFirst())
                .startsWith("INFO [HTTP.REQUEST] Request handled | duration_ms=")
                .contains("method=\"GET\" path=\"/api/v1/robots\" status=\"200\" user_id=\"u-1\"")
                .doesNotContain("secret");
    }

    @Test
    void warnsAboutARequestWithoutAValidLogin() throws Exception {
        filter.doFilter(request, response, answering(401));

        assertThat(logs.lines()).anyMatch(line -> line.startsWith("WARN [AUTH.UNAUTHORIZED]"));
    }

    @Test
    void warnsAboutARefusedAction() throws Exception {
        filter.doFilter(request, response, answering(403));

        assertThat(logs.lines()).anyMatch(line -> line.startsWith("WARN [ACCESS.FORBIDDEN]"));
    }

    @Test
    void logsAFailedRequestAsStatus500() {
        FilterChain broken = (ignored, alsoIgnored) -> {
            throw new ServletException("boom");
        };

        assertThatThrownBy(() -> filter.doFilter(request, response, broken)).isInstanceOf(ServletException.class);

        assertThat(logs.lines().getFirst()).contains("status=\"500\"");
    }

    private static FilterChain answering(int status) throws IOException {
        return (ignored, answer) -> ((HttpServletResponse) answer).setStatus(status);
    }
}
