package ru.promelectronika.chz.scanner.core.model;

import java.time.Instant;

public record DecodedCode(
        String rawString,
        double confidence,
        Instant timestamp,
        String source
) {
}
