package fleet.app;

import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every exception into a Problem Details response. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {}
