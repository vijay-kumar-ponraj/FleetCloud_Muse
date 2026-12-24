package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletRequest;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestSizeFilterTest {

    private static final int LIMIT = 16 * 1024 * 1024;

    private final ProblemWriter problems = mock(ProblemWriter.class);
    private final RequestSizeFilter filter = new RequestSizeFilter(problems);
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final FilterChain chain = mock(FilterChain.class);

    @Test
    void refusesABodyThatDeclaresMoreThanTheLimit() throws Exception {
        filter.doFilter(declaring(LIMIT + 1L), response, chain);

        verify(problems).write(response, HttpStatus.CONTENT_TOO_LARGE);
        verifyNoInteractions(chain);
    }

    @Test
    void passesABodyOfExactlyTheLimit() throws Exception {
        MockHttpServletRequest request = declaring(LIMIT);

        filter.doFilter(request, response, chain);

        verifyNoInteractions(problems);
    }

    @Test
    void stopsReadingABodyOfUnknownLengthPastTheLimit() throws Exception {
        filter.doFilter(streaming(new byte[LIMIT + 1]), response, (request, answer) -> assertThatThrownBy(
                        () -> read(request))
                .isInstanceOf(IOException.class));
    }

    @Test
    void readsABodyOfUnknownLengthWithinTheLimit() throws Exception {
        byte[] body = "{}".getBytes(java.nio.charset.StandardCharsets.UTF_8);

        filter.doFilter(streaming(body), response,
                (request, answer) -> assertThat(read(request)).isEqualTo(body.length));
    }

    private static int read(ServletRequest request) throws IOException {
        ServletInputStream body = request.getInputStream();
        int first = body.read();
        return (first < 0 ? 0 : 1) + body.readAllBytes().length;
    }

    private static MockHttpServletRequest declaring(long length) {
        return new MockHttpServletRequest("POST", "/api/v1/releases") {
            @Override
            public long getContentLengthLong() {
                return length;
            }
        };
    }

    private static MockHttpServletRequest streaming(byte[] body) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/releases") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        request.setContent(body);
        return request;
    }

    @Test
    void behavesLikeTheStreamItCounts() throws Exception {
        filter.doFilter(streaming(new byte[0]), response, (request, answer) -> {
            ServletInputStream body = request.getInputStream();
            assertThat(body.read()).isEqualTo(-1);
            assertThat(body.isFinished()).isTrue();
            assertThat(body.isReady()).isTrue();
            assertThatThrownBy(() -> body.setReadListener(null)).isInstanceOf(UnsupportedOperationException.class);
        });
    }
}
