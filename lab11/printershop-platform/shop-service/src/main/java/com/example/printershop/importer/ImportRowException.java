package com.example.printershop.importer;

import lombok.Getter;

@Getter
public class ImportRowException extends RuntimeException {

    private final int lineNumber;

    public ImportRowException(int lineNumber, String reason) {
        super(reason);
        this.lineNumber = lineNumber;
    }
}
