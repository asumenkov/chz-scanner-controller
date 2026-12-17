package ru.promelectronika.chz.scanner.validator.km;

import org.junit.jupiter.api.Test;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.ValidationError;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class KmValidatorImplTest {
    private final   KmValidatorImpl validator = new KmValidatorImpl();


    @Test
    void validate_shouldPass_forWaterCode() {
        // Вода: GTIN 04602443829017, serial 57f1GAyFZB5gV
        ParsedKm km = new ParsedKm(
                "04602443829017",
                "57f1GAyFZB5gV",
                null,
                null,
                "test",
                true,
                Map.of()
        );

        Result<Boolean, ValidationError> result = validator.validate(km);

        assertTrue(result.isSuccess(), "Валидация должна пройти успешно");
    }


    @Test
    void validate_shouldPass_forMilkCode() {
        // Молочка: GTIN 04680320031364, serial 5Ug'Wa
        ParsedKm km = new ParsedKm(
                "04680320031364",
                "5Ug'Wa",
                null,
                null,
                "test",
                true,
                Map.of()
        );

        Result<Boolean, ValidationError> result = validator.validate(km);

        assertTrue(result.isSuccess());
    }


    @Test
    void validate_shouldPass_forMedicineCode() {
        // Лекарство: GTIN 04630015113059, serial 0000E8TCTC9KR
        ParsedKm km = new ParsedKm(
                "04630015113059",
                "0000E8TCTC9KR",
                "EE11",
                "FqvG/VIK+gH823OotlTy67cDXEOtaPZ0r+5THNISOvI=",
                "test",
                true,
                Map.of()
        );

        Result<Boolean, ValidationError> result = validator.validate(km);

        assertTrue(result.isSuccess());
    }

    @Test
    void validate_shouldFail_forNullKm() {
        Result<Boolean, ValidationError> result = validator.validate(null);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().contains("ParsedKm is null"));
    }

    @Test
    void validate_shouldFail_forMissingGtin() {
        ParsedKm km = new ParsedKm(
                null,
                "12345",
                null,
                null,
                "test",
                false,
                Map.of()
        );

        Result<Boolean, ValidationError> result = validator.validate(km);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().stream()
                .anyMatch(r -> r.contains("GTIN is missing")));
    }

    @Test
    void validate_shouldFail_forMissingSerial() {
        ParsedKm km = new ParsedKm(
                "04602443829017",
                null,
                null,
                null,
                "test",
                false,
                Map.of()
        );

        Result<Boolean, ValidationError> result = validator.validate(km);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().stream()
                .anyMatch(r -> r.contains("Serial is missing")));
    }

    @Test
    void validate_shouldFail_forInvalidGtinLength() {
        ParsedKm km = new ParsedKm(
                "12345", // слишком короткий
                "serial",
                null,
                null,
                "test",
                false,
                Map.of()
        );

        Result<Boolean, ValidationError> result = validator.validate(km);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().stream()
                .anyMatch(r -> r.contains("GTIN length")));
    }

    @Test
    void validate_shouldFail_forInvalidGtinChecksum() {
        // GTIN с неправильной контрольной цифрой (последняя цифра 0 вместо 7)
        ParsedKm km = new ParsedKm(
                "04602443829010", // должно быть 04602443829017
                "serial",
                null,
                null,
                "test",
                false,
                Map.of()
        );

        Result<Boolean, ValidationError> result = validator.validate(km);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().stream()
                .anyMatch(r -> r.contains("GTIN checksum")));
    }

    @Test
    void validate_shouldFail_forInvalidSerialLength() {
        ParsedKm km = new ParsedKm(
                "04602443829017",
                "12345678901234", // 14 символов, максимум 13
                null,
                null,
                "test",
                false,
                Map.of()
        );

        Result<Boolean, ValidationError> result = validator.validate(km);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().stream()
                .anyMatch(r -> r.contains("Serial length")));
    }

}