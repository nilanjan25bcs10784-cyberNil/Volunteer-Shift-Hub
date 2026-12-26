package edu.sst.volunteershifthub.exception;

import edu.sst.volunteershifthub.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidNullException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String VALIDATION_FAILED = "Validation failed";

    @ExceptionHandler(OrganizerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrganizerProfileNotFound(OrganizerProfileNotFoundException ex,
                                                                        HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(VolunteerShiftNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVolunteerShiftNotFound(VolunteerShiftNotFoundException ex,
                                                                      HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateOrganizerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateOrganizerProfileEmail(
            DuplicateOrganizerProfileEmailException ex, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(InvalidRequestException ex,
                                                              HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Map.of());
    }

    /** An invalid body on a method with no other validated parameters (POST). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(MethodArgumentNotValidException ex,
                                                              HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        addFieldErrors(errors, ex.getFieldErrors());
        return respond(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, errors);
    }

    /**
     * An invalid path variable or query parameter. Spring also reports an invalid body this way when the
     * same method has a validated path variable (PUT and PATCH), so body fields are listed here too.
     */
    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        if (ex instanceof HandlerMethodValidationException invalid) {
            for (ParameterValidationResult result : invalid.getParameterValidationResults()) {
                if (result instanceof ParameterErrors body) {
                    addFieldErrors(errors, body.getFieldErrors());
                } else {
                    String name = result.getMethodParameter().getParameterName();
                    for (MessageSourceResolvable error : result.getResolvableErrors()) {
                        addError(errors, name, error.getDefaultMessage());
                    }
                }
            }
        } else if (ex instanceof ConstraintViolationException invalid) {
            for (ConstraintViolation<?> violation : invalid.getConstraintViolations()) {
                String name = "";
                for (Path.Node node : violation.getPropertyPath()) {
                    name = node.toString();
                }
                addError(errors, name, violation.getMessage());
            }
        }
        return respond(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, errors);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            return respond(HttpStatus.BAD_REQUEST, "Invalid parameter value", request,
                    Map.of(mismatch.getName(), "has the wrong type"));
        }
        if (ex instanceof MissingServletRequestParameterException missing) {
            return respond(HttpStatus.BAD_REQUEST, "Missing required parameter", request,
                    Map.of(missing.getParameterName(), "is required"));
        }
        // Valid JSON with an unusable value, such as an explicit null in PATCH, has the path of the field.
        if (ex.getCause() instanceof JacksonException json && !json.getPath().isEmpty()) {
            String field = json.getPath().getFirst().getPropertyName();
            if (field != null) {
                return respond(HttpStatus.BAD_REQUEST, "Invalid request body", request,
                        Map.of(field, json instanceof InvalidNullException ? "must not be null"
                                : "has an invalid value"));
            }
        }
        return respond(HttpStatus.BAD_REQUEST, "Malformed or missing request body", request, Map.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                                  HttpServletRequest request) {
        return respond(ex.getStatusCode(), ex.getHeaders(), "Method " + ex.getMethod() + " is not supported",
                request, Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
                                                                     HttpServletRequest request) {
        return respond(ex.getStatusCode(), ex.getHeaders(), "Content type is not supported, use application/json",
                request, Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotAcceptable(HttpMediaTypeNotAcceptableException ex,
                                                                      HttpServletRequest request) {
        return respond(ex.getStatusCode(), ex.getHeaders(), "Only application/json responses are available",
                request, Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleUnknownRoute(NoResourceFoundException ex,
                                                            HttpServletRequest request) {
        return respond(ex.getStatusCode(), "Route not found", request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
    }

    private static void addFieldErrors(Map<String, String> errors, List<FieldError> fieldErrors) {
        for (FieldError error : fieldErrors) {
            addError(errors, error.getField(), error.getDefaultMessage());
        }
    }

    /** One field can break several rules, so its messages are joined in a fixed order. */
    private static void addError(Map<String, String> errors, String name, String message) {
        errors.merge(name, message, (a, b) -> a.compareTo(b) <= 0 ? a + "; " + b : b + "; " + a);
    }

    private static ResponseEntity<ErrorResponse> respond(HttpStatusCode status, String message,
                                                         HttpServletRequest request, Map<String, String> errors) {
        return respond(status, HttpHeaders.EMPTY, message, request, errors);
    }

    private static ResponseEntity<ErrorResponse> respond(HttpStatusCode status, HttpHeaders headers, String message,
                                                         HttpServletRequest request, Map<String, String> errors) {
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
    }
}
