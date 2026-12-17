package ru.promelectronika.chz.scanner.core.exception;

public record ParseError(
        String message,
        String rawString
) {
}
