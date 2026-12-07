package ma.enset.poc.transfer.exception;

import org.axonframework.commandhandling.CommandExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(ConflictException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<Map<String, Object>> handleInsufficient(InsufficientBalanceException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", 422);
        body.put("error", "Unprocessable Entity");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(422).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "Invalid field")
                .findFirst()
                .orElse("Validation error");
        return build(HttpStatus.BAD_REQUEST, msg);
    }

    @ExceptionHandler(CommandExecutionException.class)
    public ResponseEntity<Map<String, Object>> handleCommandExecution(CommandExecutionException ex) {
        Throwable cause = ex.getCause();
        while (cause instanceof CommandExecutionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof BadRequestException) {
            return build(HttpStatus.BAD_REQUEST, cause.getMessage());
        }
        if (cause instanceof NotFoundException) {
            return build(HttpStatus.NOT_FOUND, cause.getMessage());
        }
        if (cause instanceof ConflictException) {
            return build(HttpStatus.CONFLICT, cause.getMessage());
        }
        if (cause instanceof InsufficientBalanceException) {
            Map<String, Object> body = new HashMap<>();
            body.put("timestamp", Instant.now().toString());
            body.put("status", 422);
            body.put("error", "Unprocessable Entity");
            body.put("message", cause.getMessage());
            return ResponseEntity.status(422).body(body);
        }
        String message = cause != null ? cause.getMessage() : ex.getMessage();
        if (message == null || message.isBlank()) {
            message = "Unexpected error";
        }
        if (message.toLowerCase().contains("insufficient balance")) {
            Map<String, Object> body = new HashMap<>();
            body.put("timestamp", Instant.now().toString());
            body.put("status", 422);
            body.put("error", "Unprocessable Entity");
            body.put("message", "Insufficient balance");
            return ResponseEntity.status(422).body(body);
        }
        return build(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOther(Exception ex) {
        // Axon wraps remote command handler failures (e.g. AxonServerRemoteCommandHandlingException),
        // so the domain exception is recovered from the cause chain or the message text.
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof InsufficientBalanceException) {
                Map<String, Object> body = new HashMap<>();
                body.put("timestamp", Instant.now().toString());
                body.put("status", 422);
                body.put("error", "Unprocessable Entity");
                body.put("message", cause.getMessage());
                return ResponseEntity.status(422).body(body);
            }
        }
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            message = "Unexpected error";
        }
        if (message.toLowerCase().contains("insufficient balance")) {
            Map<String, Object> body = new HashMap<>();
            body.put("timestamp", Instant.now().toString());
            body.put("status", 422);
            body.put("error", "Unprocessable Entity");
            body.put("message", "Insufficient balance");
            return ResponseEntity.status(422).body(body);
        }
        return build(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}