package ticketflow.bookingservice;

import feign.FeignException;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Client ou événement introuvable
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> notFound() {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "Client ou événement introuvable"
        );
    }

    // Microservice indisponible
    @ExceptionHandler({
            RetryableException.class,
            CallNotPermittedException.class
    })
    public ResponseEntity<Map<String, Object>> unavailable() {

        return buildResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Microservice temporairement indisponible"
        );
    }

    // Erreurs provenant de BookingService
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleStatusException(
            ResponseStatusException exception) {

        Map<String, Object> response = new HashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put("status", exception.getStatusCode().value());
        response.put("message", exception.getReason());

        return ResponseEntity
                .status(exception.getStatusCode())
                .body(response);
    }

    // Erreurs de validation des données
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException exception) {

        Map<String, String> errors = new HashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        Map<String, Object> response = new HashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put("status", 400);
        response.put("message", "Données invalides");
        response.put("errors", errors);

        return ResponseEntity.badRequest().body(response);
    }

    // Autres erreurs de communication OpenFeign
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> handleFeignException(
            FeignException exception) {

        return buildResponse(
                HttpStatus.BAD_GATEWAY,
                "Erreur de communication avec un microservice"
        );
    }

    // Construction de la réponse d'erreur
    private ResponseEntity<Map<String, Object>> buildResponse(
            HttpStatus status, String message) {

        Map<String, Object> response = new HashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put("status", status.value());
        response.put("error", status.getReasonPhrase());
        response.put("message", message);

        return ResponseEntity.status(status).body(response);
    }
}