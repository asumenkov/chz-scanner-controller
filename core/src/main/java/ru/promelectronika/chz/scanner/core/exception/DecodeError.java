package ru.promelectronika.chz.scanner.core.exception;

public record DecodeError(
        String message,
        Throwable cause
) {
}
