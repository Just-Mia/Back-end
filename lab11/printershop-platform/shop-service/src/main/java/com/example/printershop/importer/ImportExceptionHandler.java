package com.example.printershop.importer;

import com.example.printershop.exception.ApplicationErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ImportExceptionHandler {

    @ExceptionHandler(ImportException.class)
    public ResponseEntity<ApplicationErrorResponse> handle(ImportException ex) {
        return ResponseEntity.status(ex.getStatus()).body(new ApplicationErrorResponse(ex.getMessage()));
    }
}
