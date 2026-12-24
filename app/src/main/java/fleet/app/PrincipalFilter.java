package fleet.app;

import fleet.permissions.domain.Principal;
import fleet.permissions.service.PrincipalService;
import fleet.permissions.service.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/** Loads the person named by the token, and binds them to the rest of the request. */
class PrincipalFilter extends OncePerRequestFilter {

    private final PrincipalService principals;
    private final TenantContext context;
    private final ProblemWriter problems;

    PrincipalFilter(PrincipalService principals, TenantContext context, ProblemWriter problems) {
        this.principals = principals;
        this.context = context;
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token)) {
            chain.doFilter(request, response);
            return;
        }
        // The token only says who the caller is. Role and active flag come from the database.
        Optional<Principal> person = principals.find(token.getName()).filter(Principal::active);
        if (person.isEmpty()) {
            problems.write(response, HttpStatus.UNAUTHORIZED);
            return;
        }
        try {
            context.<Void, Exception>callAs(person.get(), () -> {
                chain.doFilter(request, response);
                return null;
            });
        } catch (IOException | ServletException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
