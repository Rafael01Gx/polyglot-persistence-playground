package br.com.polyanalyzer.infrastructure.config;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<Map<String, String>> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toFieldError)
                .toList();

        return ResponseEntity.badRequest().body(Map.ofEntries(
                Map.entry("timestamp", Instant.now().toString()),
                Map.entry("status", HttpStatus.BAD_REQUEST.value()),
                Map.entry("error", "Validation failed"),
                Map.entry("fieldErrors", fieldErrors)
        ));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException ex) {
        List<Map<String, String>> violations = ex.getConstraintViolations().stream()
                .map(cv -> Map.of(
                        "field", cv.getPropertyPath().toString(),
                        "message", cv.getMessage()
                )).toList();

        return ResponseEntity.badRequest().body(Map.ofEntries(
                Map.entry("timestamp", Instant.now().toString()),
                Map.entry("status", HttpStatus.BAD_REQUEST.value()),
                Map.entry("error", "Validation failed"),
                Map.entry("fieldErrors", violations)
        ));
    }

    private Map<String, String> toFieldError(FieldError fe) {
        return Map.of(
                "field", fe.getField(),
                "message", fe.getDefaultMessage() == null ? "invalid value" : fe.getDefaultMessage()
        );
    }
}

