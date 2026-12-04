package com.campusgrid.web;

import com.campusgrid.service.NotFoundException;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Every API failure becomes {"error": "readable message"}. */
@RestControllerAdvice(annotations = RestController.class)
public class ApiErrors {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> bad(IllegalArgumentException e) { return body(400, e.getMessage()); }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<?> unreadable(HttpMessageNotReadableException e) { return body(400, "The request could not be read"); }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<?> missing(NotFoundException e) { return body(404, e.getMessage()); }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<?> denied(AccessDeniedException e) { return body(403, e.getMessage()); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict(DataIntegrityViolationException e) {
        return body(409, "This would duplicate an existing record, or the record is still used elsewhere (for example in a saved timetable)");
    }

    private static ResponseEntity<?> body(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
