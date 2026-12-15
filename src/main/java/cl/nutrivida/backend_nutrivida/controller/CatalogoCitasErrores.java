package cl.nutrivida.backend_nutrivida.controller;

import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.LinkedHashMap;

@RestControllerAdvice(assignableTypes = {CitaController.class, ServicioController.class, NutricionistaController.class,
        CategoriaController.class, ClinicaController.class, ContactoController.class})
public class CatalogoCitasErrores {
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridad() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La operación entra en conflicto con un registro o una restricción. Actualiza los datos e inténtalo nuevamente.");
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ProblemDetail concurrencia() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La agenda está siendo actualizada. Vuelve a consultar la disponibilidad e inténtalo nuevamente.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validacion(MethodArgumentNotValidException error) {
        var detalle = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Revisa los datos del formulario.");
        var errores = new LinkedHashMap<String, String>();
        error.getBindingResult().getFieldErrors().forEach(e -> errores.putIfAbsent(e.getField(), e.getDefaultMessage()));
        detalle.setProperty("errores", errores);
        return detalle;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail parametros() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Revisa los parámetros de la petición.");
    }
}
