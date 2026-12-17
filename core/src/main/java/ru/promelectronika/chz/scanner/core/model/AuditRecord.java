package ru.promelectronika.chz.scanner.core.model;

import java.time.Instant;

public record AuditRecord(
        Instant timestamp,
        String source,
        String stage,          // DECODED, PARSED, VALIDATED, CHECKED, SENT, ERROR
        String rawString,
        String gtin,
        String serial,
        String status,         // SUCCESS, FAILURE
        String details
) {
}
