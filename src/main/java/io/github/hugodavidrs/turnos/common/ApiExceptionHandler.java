package io.github.hugodavidrs.turnos.common;

import java.net.URI;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce excepciones a respuestas RFC 9457 ({@code application/problem+json}).
 * Hereda de {@link ResponseEntityExceptionHandler} para que los errores propios de Spring MVC
 * (validación, JSON mal formado, parámetros inválidos) usen el mismo formato.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    static final String TYPE_BASE = "https://github.com/HugoDavidRS/turnos-api/blob/main/docs/errores.md#";

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "no-encontrado", "Recurso no encontrado", ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    ProblemDetail businessRule(BusinessRuleException ex) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, ex.code(), "Regla de negocio", ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail conflict(ConflictException ex) {
        return problem(HttpStatus.CONFLICT, ex.code(), "Conflicto", ex.getMessage());
    }

    /** Dos personas modificaron la misma cita al mismo tiempo (columna version). */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail optimisticLock(OptimisticLockingFailureException ex) {
        return problem(HttpStatus.CONFLICT, "modificacion-concurrente", "Conflicto",
                "Alguien más modificó este recurso; vuelve a consultarlo e inténtalo de nuevo");
    }

    /**
     * La base abortó la operación por un candado (deadlock 40P01 o tiempo de espera agotado).
     * Es un choque momentáneo entre peticiones simultáneas: se responde 409 y se puede reintentar.
     */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ProblemDetail pessimisticLock(PessimisticLockingFailureException ex) {
        logger.warn("Operación abortada por un candado de la base", ex);
        return problem(HttpStatus.CONFLICT, "conflicto-concurrente", "Conflicto",
                "Otra petición estaba usando los mismos datos; inténtalo de nuevo");
    }

    /** Una restricción de la base que el código no tradujo antes. No se filtra el SQL al cliente. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail dataIntegrity(DataIntegrityViolationException ex) {
        logger.warn("Restricción de base de datos violada", ex);
        return problem(HttpStatus.CONFLICT, "conflicto-de-datos", "Conflicto",
                "La operación choca con datos existentes");
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail badCredentials(BadCredentialsException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "credenciales-invalidas", "No autenticado", ex.getMessage());
    }

    /** Falta el token, está mal firmado o ya expiró. No se detalla cuál para no dar pistas. */
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> unauthenticated(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problem(HttpStatus.UNAUTHORIZED, "no-autenticado", "No autenticado",
                        "Hace falta un token válido en el encabezado Authorization: Bearer"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail forbidden(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "sin-permiso", "Sin permiso",
                "Tu cuenta no tiene permiso para esta operación");
    }

    static ProblemDetail problem(HttpStatus status, String code, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(TYPE_BASE + code));
        pd.setTitle(title);
        pd.setProperty("code", code);
        return pd;
    }
}
