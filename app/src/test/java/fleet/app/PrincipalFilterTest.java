package fleet.app;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fleet.permissions.domain.Principal;
import fleet.permissions.domain.Role;
import fleet.permissions.service.PrincipalService;
import fleet.permissions.service.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class PrincipalFilterTest {

    private final PrincipalService principals = mock(PrincipalService.class);
    private final PrincipalFilter filter =
            new PrincipalFilter(principals, new TenantContext(), mock(ProblemWriter.class));

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void reportsAFailureToWriteTheResponse() throws Exception {
        Jwt token = Jwt.withTokenValue("t").header("alg", "none").subject("u-1").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token));
        when(principals.find("u-1"))
                .thenReturn(Optional.of(
                        new Principal("u-1", Role.ADMIN, null, Set.of(), Set.of(), Set.of(), true)));
        FilterChain chain = mock(FilterChain.class);
        doThrow(new IOException("connection lost")).when(chain).doFilter(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());

        assertThatThrownBy(() ->
                        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain))
                .isInstanceOf(ServletException.class)
                .hasRootCauseMessage("connection lost");
    }
}
