package com.expense.expensetracker.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private boolean isApiRequest(HttpServletRequest req) {
        return req.getRequestURI().startsWith("/api/");
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorBody(404, "NOT_FOUND", ex.getMessage(), null));
        }
        return errorView(HttpStatus.NOT_FOUND, "Expense Not Found", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(errorBody(400, "VALIDATION_ERROR", "Validation failed", fieldErrors));
        }
        return errorView(HttpStatus.BAD_REQUEST, "Invalid Request", "Please check your submitted form values.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Object handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        String msg = "Invalid parameter value for '" + ex.getName() + "'";
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorBody(400, "INVALID_PARAMETER", msg, null));
        }
        return errorView(HttpStatus.BAD_REQUEST, "Invalid Parameter", msg);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Object handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        String msg = "HTTP method " + ex.getMethod() + " is not supported for this endpoint.";
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                    .body(errorBody(405, "METHOD_NOT_ALLOWED", msg, null));
        }
        return errorView(HttpStatus.METHOD_NOT_ALLOWED, "Method Not Allowed", msg);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNoResource(NoResourceFoundException ex, HttpServletRequest req) {
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(errorBody(404, "NOT_FOUND", "Endpoint not found", null));
        }
        return errorView(HttpStatus.NOT_FOUND, "Page Not Found", "The requested page could not be found.");
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneric(Exception ex, HttpServletRequest req) {
        log.error("Unhandled error on {} {}", req.getMethod(), req.getRequestURI(), ex);
        String safeMsg = "An unexpected error occurred. Please try again later.";
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorBody(500, "INTERNAL_ERROR", safeMsg, null));
        }
        return errorView(HttpStatus.INTERNAL_SERVER_ERROR, "Something Went Wrong", safeMsg);
    }

    private Map<String, Object> errorBody(int status, String code, String message, Map<String, String> details) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status);
        body.put("code", code);
        body.put("message", message);
        if (details != null && !details.isEmpty()) {
            body.put("details", details);
        }
        return body;
    }

    private ModelAndView errorView(HttpStatus status, String title, String message) {
        ModelAndView mav = new ModelAndView("error");
        mav.setStatus(status);
        mav.addObject("statusCode", status.value());
        mav.addObject("title", title);
        mav.addObject("message", message);
        return mav;
    }
}
