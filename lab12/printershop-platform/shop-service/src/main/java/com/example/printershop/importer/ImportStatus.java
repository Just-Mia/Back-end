package com.example.printershop.importer;

public record ImportStatus(long executionId, String status, String exitCode, String startTime, String endTime,
                           long read, long write, long filter, long skip,
                           long readSkip, long processSkip, long writeSkip) {
}
