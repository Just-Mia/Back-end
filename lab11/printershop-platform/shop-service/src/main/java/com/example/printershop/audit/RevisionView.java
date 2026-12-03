package com.example.printershop.audit;

import java.time.Instant;
import java.util.Map;

public record RevisionView(int revision, Instant revisionDate, String author, String type,
                           Map<String, Object> snapshot) {
}
