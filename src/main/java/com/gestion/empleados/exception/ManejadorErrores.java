package com.gestion.empleados.exception;

import static com.gestion.empleados.exception.Problemas.crear;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    @ExceptionHandler(SolicitudInvalidaException.class)
    public ProblemDetail solicitudInvalida(SolicitudInvalidaException ex) {
        return crear(HttpStatus.BAD_REQUEST, "Solicitud inválida", ex.getMessage());
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ProblemDetail credencialesInvalidas(CredencialesInvalidasException ex) {
        return crear(HttpStatus.UNAUTHORIZED, "Credenciales inválidas", ex.getMessage());
    }

    @ExceptionHandler(DemasiadosIntentosException.class)
    public ResponseEntity<ProblemDetail> demasiadosIntentos(DemasiadosIntentosException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundosDeEspera()))
                .body(crear(HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos", ex.getMessage()));
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ProblemDetail noEncontrado(RecursoNoEncontradoException ex) {
        return crear(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ProblemDetail reglaNegocio(ReglaNegocioException ex) {
        return crear(HttpStatus.CONFLICT, "Operación no permitida", ex.getMessage());
    }

    @ExceptionHandler(PrecondicionRequeridaException.class)
    public ProblemDetail precondicionRequerida(PrecondicionRequeridaException ex) {
        return crear(HttpStatus.PRECONDITION_REQUIRED, "Falta la versión del registro", ex.getMessage());
    }

    @ExceptionHandler(VersionDesactualizadaException.class)
    public ProblemDetail versionDesactualizada(VersionDesactualizadaException ex) {
        return crear(HttpStatus.PRECONDITION_FAILED, "Versión desactualizada", ex.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail edicionSimultanea(OptimisticLockingFailureException ex) {
        return crear(HttpStatus.CONFLICT, "Edición simultánea",
                "Otra persona modificó el registro al mismo tiempo. Consulte los datos actuales e intente de nuevo.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridad(DataIntegrityViolationException ex) {
        return crear(HttpStatus.CONFLICT, "Datos en conflicto",
                "La operación incumple una restricción de la base de datos (por ejemplo, un correo o un documento repetido).");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errores = new TreeMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errores.putIfAbsent(error.getField(), error.getDefaultMessage()));
        ProblemDetail detalle = crear(HttpStatus.BAD_REQUEST, "Datos inválidos", "Revise los campos indicados.");
        detalle.setProperty("errores", errores);
        return handleExceptionInternal(ex, detalle, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(ex, crear(HttpStatus.BAD_REQUEST, "Solicitud inválida",
                "El JSON está mal formado o contiene un valor no permitido."), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String mensajes = ex.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage).distinct().collect(Collectors.joining(". "));
        return handleExceptionInternal(ex, crear(HttpStatus.BAD_REQUEST, "Solicitud inválida", mensajes),
                headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String campo = ex instanceof MethodArgumentTypeMismatchException dato ? dato.getName() : "enviado";
        return handleExceptionInternal(ex, crear(HttpStatus.BAD_REQUEST, "Solicitud inválida",
                "El valor del parámetro '%s' no es válido.".formatted(campo)), headers, status, request);
    }
}
