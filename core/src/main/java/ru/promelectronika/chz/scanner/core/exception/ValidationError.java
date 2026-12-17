package ru.promelectronika.chz.scanner.core.exception;

import java.util.List;

public record ValidationError(
        List<String> reasons
) {
}
