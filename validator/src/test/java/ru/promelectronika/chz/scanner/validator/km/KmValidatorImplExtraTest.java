package ru.promelectronika.chz.scanner.validator.km;

import org.junit.jupiter.api.Test;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.ValidationError;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Дополнительные кейсы валидатора, не покрытые KmValidatorImplTest:
 * пустые строки вместо null, накопление нескольких ошибок, границы длины serial.
 */
class KmValidatorImplExtraTest {

    private final KmValidatorImpl validator = new KmValidatorImpl();

    private static ParsedKm km(String gtin, String serial) {
        return new ParsedKm(gtin, serial, null, null, "raw", true, Map.of());
    }

    @Test
    void validate_shouldFail_forEmptyGtin() {
        Result<Boolean, ValidationError> result = validator.validate(km("", "SERIAL1"));

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().contains("GTIN is missing"));
    }

    @Test
    void validate_shouldFail_forEmptySerial() {
        Result<Boolean, ValidationError> result = validator.validate(km("04602443829017", ""));

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().contains("Serial is missing"));
    }

    @Test
    void validate_shouldAccumulateMultipleErrors() {
        // И GTIN неверный (не цифры), и serial слишком длинный — обе ошибки на месте
        Result<Boolean, ValidationError> result =
                validator.validate(km("abcdefghijklmn0p", "X".repeat(14)));

        assertFalse(result.isSuccess());
        var reasons = result.getErrorOrThrow().reasons();
        assertEquals(2, reasons.size(), reasons.toString());
        assertTrue(reasons.get(0).contains("GTIN"));
        assertTrue(reasons.get(1).contains("Serial"));
    }

    @Test
    void validate_shouldPass_forSerialOfMaxLength13() {
        Result<Boolean, ValidationError> result =
                validator.validate(km("04602443829017", "1234567890123")); // ровно 13

        assertTrue(result.isSuccess());
        assertTrue(result.getOrThrow());
    }

    @Test
    void validate_shouldFail_forSerialOfLength14() {
        Result<Boolean, ValidationError> result =
                validator.validate(km("04602443829017", "12345678901234")); // 14 > max

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().get(0).contains("Serial length"));
    }

    @Test
    void validate_shouldReportNonDigitsBeforeChecksum() {
        // Длина 14, но есть буквы: сообщение должно быть про цифры, а не про checksum
        Result<Boolean, ValidationError> result =
                validator.validate(km("0460244382901A", "SERIAL1"));

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().get(0).contains("only digits"));
    }

    @Test
    void validate_shouldPass_forAnotherValidGtinChecksum() {
        // GTIN 04680320031364 — контрольная цифра корректна (молочная продукция из тестов парсера)
        Result<Boolean, ValidationError> result =
                validator.validate(km("04680320031364", "5Ug'Wa"));

        assertTrue(result.isSuccess());
    }

    @Test
    void validate_shouldFail_forWrongChecksumDigitOnly() {
        // Меняем последнюю (контрольную) цифру заведомо валидного GTIN
        Result<Boolean, ValidationError> result =
                validator.validate(km("04602443829018", "SERIAL1")); // было ...017

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().reasons().get(0).contains("checksum"));
    }
}
