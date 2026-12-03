package com.example.printershop.report;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ReportException extends RuntimeException {

    private final HttpStatus status;

    public ReportException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public ReportException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }
}
