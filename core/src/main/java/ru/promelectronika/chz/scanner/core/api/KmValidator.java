package ru.promelectronika.chz.scanner.core.api;

import ru.promelectronika.chz.scanner.core.exception.ValidationError;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

public interface KmValidator {
    Result<Boolean, ValidationError> validate (ParsedKm km);
}
