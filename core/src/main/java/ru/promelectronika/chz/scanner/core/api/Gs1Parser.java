package ru.promelectronika.chz.scanner.core.api;

import ru.promelectronika.chz.scanner.core.exception.ParseError;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

public interface Gs1Parser {
    Result<ParsedKm, ParseError> parse(String raw);
}
