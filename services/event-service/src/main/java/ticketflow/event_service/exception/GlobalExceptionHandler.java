package ticketflow.event_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Gestion des erreurs métier
    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleBusinessException(
            ResponseStatusException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                ex.getStatusCode(),
                ex.getReason() != null
                        ? ex.getReason()
                        : "Une erreur est survenue"
        );

        switch (ex.getStatusCode().value()) {

            case 400 ->
                problem.setTitle("Requête invalide");

            case 404 ->
                problem.setTitle("Événement introuvable");

            case 409 ->
                problem.setTitle("Conflit métier");

            default ->
                problem.setTitle("Erreur de traitement");
        }

        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    // Gestion des erreurs de validation
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationException(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new LinkedHashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.putIfAbsent(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Les données saisies sont invalides"
        );

        problem.setTitle("Erreur de validation");
        problem.setProperty("errors", errors);
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    // Gestion du JSON incorrect
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleInvalidJson(
            HttpMessageNotReadableException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Le format JSON ou le type des données est incorrect"
        );

        problem.setTitle("Format invalide");
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    // Gestion des paramètres incorrects
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Le paramètre " + ex.getName() + " est invalide"
        );

        problem.setTitle("Paramètre incorrect");
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }

    // Gestion des paramètres manquants
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail handleMissingParameter(
            MissingServletRequestParameterException ex) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Le paramètre " + ex.getParameterName()
                        + " est obligatoire"
        );

        problem.setTitle("Paramètre manquant");
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }
}