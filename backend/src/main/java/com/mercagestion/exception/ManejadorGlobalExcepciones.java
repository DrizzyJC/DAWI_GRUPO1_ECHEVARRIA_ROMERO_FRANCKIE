package com.mercagestion.exception;

import com.mercagestion.dto.ErrorCargaResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class ManejadorGlobalExcepciones {

    private static final MediaType TEXTO = MediaType.parseMediaType("text/plain;charset=UTF-8");

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<String> reglaNegocio(ReglaNegocioException e) {
        return texto(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<String> noEncontrado(RecursoNoEncontradoException e) {
        return texto(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(SolicitudInvalidaException.class)
    public ResponseEntity<String> solicitudInvalida(SolicitudInvalidaException e) {
        return texto(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<String> credencialesInvalidas(CredencialesInvalidasException e) {
        return texto(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(CargaInvalidaException.class)
    public ResponseEntity<ErrorCargaResponse> cargaInvalida(CargaInvalidaException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorCargaResponse(e.getMessage(), e.getErrores()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<String> validacion(MethodArgumentNotValidException e) {
        String mensaje = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .distinct()
                .reduce((a, b) -> a + " " + b)
                .orElse("Los datos enviados no son válidos.");
        return texto(HttpStatus.BAD_REQUEST, mensaje);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<String> solicitudMalFormada(Exception e) {
        return texto(HttpStatus.BAD_REQUEST, "Los datos enviados no tienen el formato esperado.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<String> archivoMuyGrande(MaxUploadSizeExceededException e) {
        return texto(HttpStatus.BAD_REQUEST, "El archivo supera el tamaño máximo permitido (5 MB).");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<String> sinPermiso(AccessDeniedException e) {
        return texto(HttpStatus.FORBIDDEN, "No tiene permisos para realizar esta operación.");
    }

    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<String> concurrencia(ConcurrencyFailureException e) {
        return texto(HttpStatus.CONFLICT,
                "Otro usuario modificó estos datos al mismo tiempo. Actualice la pantalla y vuelva a intentar.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> integridad(DataIntegrityViolationException e) {
        log.warn("Restricción de datos incumplida: {}", e.getMostSpecificCause().getMessage());
        return texto(HttpStatus.CONFLICT,
                "La operación no se pudo completar porque entra en conflicto con datos ya registrados.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> inesperado(Exception e) {
        if (e instanceof ErrorResponse respuesta) {
            int codigo = respuesta.getStatusCode().value();
            String mensaje = codigo == 404 ? "No se encontró lo que se pidió." : "No se pudo atender la solicitud.";
            return ResponseEntity.status(respuesta.getStatusCode()).contentType(TEXTO).body(mensaje);
        }
        log.error("Error inesperado", e);
        return texto(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado en el servidor.");
    }

    private ResponseEntity<String> texto(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).contentType(TEXTO).body(mensaje);
    }
}
