package ru.promelectronika.chz.scanner.core.model;

import ru.promelectronika.chz.scanner.core.api.ChzStatus;
import ru.promelectronika.chz.scanner.core.api.OnesStatus;

import java.time.Instant;

public record CheckResult(
        ParsedKm parsedKm,
        ChzStatus chzStatus,
        OnesStatus onesStatus,
        String errorDetails,
        Instant timestamp
) {

}
