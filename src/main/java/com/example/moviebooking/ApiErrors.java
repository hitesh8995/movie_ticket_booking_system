package com.example.moviebooking;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.*;

@RestControllerAdvice
class ApiErrors {
    static ResponseStatusException missing(String type) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, type + " not found");
    }

    static ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail handle(ResponseStatusException ex) {
        return ex.getBody();
    }
}
