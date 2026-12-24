package fleet.app;

import fleet.common.logging.FleetCloudLoggerStore;
import org.springframework.http.HttpStatus;
import java.util.Map;
import java.util.HashMap;
import java.time.Duration;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Gives each request an id, for the logs and the error responses, and logs one line for it. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String id = UUID.randomUUID().toString();
        response.setHeader(Constants.RequestIdFilter.HEADER, id);
        long started = System.nanoTime();
        boolean handled = false;
        try (MDC.MDCCloseable ignored = MDC.putCloseable(Constants.RequestIdFilter.LOG_KEY, id)) {
            try {
                chain.doFilter(request, response);
                handled = true;
            } finally {
                log(request, handled ? response.getStatus() : HttpStatus.INTERNAL_SERVER_ERROR.value(), started);
            }
        }
    }

    /** The query and the body stay out, because they can hold personal data. */
    private static void log(HttpServletRequest request, int status, long started) {
        Map<String, String> params = new HashMap<>();
        params.put("method", request.getMethod());
        params.put("path", request.getRequestURI());
        params.put("status", String.valueOf(status));
        params.put("duration_ms", String.valueOf(Duration.ofNanos(System.nanoTime() - started).toMillis()));
        Object user = request.getAttribute(Constants.RequestIdFilter.USER_ATTRIBUTE);
        if (user != null) {
            params.put("user_id", user.toString());
        }
        if (HttpStatus.UNAUTHORIZED.value() == status) {
            FleetCloudLoggerStore.AUTH_REJECTED.log(params);
        } else if (HttpStatus.FORBIDDEN.value() == status) {
            FleetCloudLoggerStore.ACCESS_DENIED.log(params);
        }
        FleetCloudLoggerStore.HTTP_REQUEST.log(params);
    }
}
