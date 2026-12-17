package ru.promelectronika.chz.scanner.core.api;

import ru.promelectronika.chz.scanner.core.model.ParsedKm;

public interface ChzClient {
    ChzStatus check(ParsedKm km);
}
