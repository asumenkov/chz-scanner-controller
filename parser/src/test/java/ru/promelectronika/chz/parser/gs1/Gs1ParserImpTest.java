package ru.promelectronika.chz.parser.gs1;

import org.junit.jupiter.api.Test;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.ParseError;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

import static org.junit.jupiter.api.Assertions.*;

class Gs1ParserImpTest {
    private final  Gs1ParserImpl parser = new Gs1ParserImpl();


    @Test
    void parse_shouldParseWaterCode() {
        // Вода: ␝01046024438290172157f1GAyFZB5gV␝93SzCL
        String raw = "\u001D01046024438290172157f1GAyFZB5gV\u001D93SzCL";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertTrue(result.isSuccess());
        ParsedKm km = result.getOrThrow();

        assertEquals("04602443829017", km.gtin());
        assertEquals("57f1GAyFZB5gV", km.serial());
        assertNull(km.key());
        assertNull(km.cryptoTail());
        assertTrue(km.validStructure());
        assertEquals(1, km.additionalData().size());
        assertEquals("SzCL", km.additionalData().get("93"));
    }

    @Test
    void parse_shouldParseMilkCode() {
        // Молочка: ␝0104680320031364215Ug'Wa␝93EiIN
        String raw = "\u001D0104680320031364215Ug'Wa\u001D93EiIN";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertTrue(result.isSuccess());
        ParsedKm km = result.getOrThrow();

        assertEquals("04680320031364", km.gtin());
        assertEquals("5Ug'Wa", km.serial());
        assertNull(km.key());
        assertNull(km.cryptoTail());
        assertTrue(km.validStructure());
        assertEquals("EiIN", km.additionalData().get("93"));
    }

    @Test
    void parse_shouldParseMedicineCode() {
        // Лекарство: ␝0104630015113059210000E8TCTC9KR␝91EE11␝92FqvG/VIK+gH823OotlTy67cDXEOtaPZ0r+5THNISOvI=
        String raw = "\u001D0104630015113059210000E8TCTC9KR\u001D91EE11\u001D92FqvG/VIK+gH823OotlTy67cDXEOtaPZ0r+5THNISOvI=";
        Result<ParsedKm, ParseError> result = parser.parse(raw);

        if (!result.isSuccess()) {
            System.out.println("Ошибка парсинга: " + result.getErrorOrThrow().message());
        }

        assertTrue(result.isSuccess(), "Парсинг должен быть успешным. Ошибка: " +
                (result.isSuccess() ? "" : result.getErrorOrThrow().message()));

        ParsedKm km = result.getOrThrow();
        assertEquals("04630015113059", km.gtin());
        assertEquals("0000E8TCTC9KR", km.serial());
        assertEquals("EE11", km.key());
        assertEquals("FqvG/VIK+gH823OotlTy67cDXEOtaPZ0r+5THNISOvI=", km.cryptoTail());
        assertTrue(km.validStructure());
        assertTrue(km.additionalData().isEmpty());
    }

    @Test
    void parse_shouldReturnFailure_forEmptyString() {
        Result<ParsedKm, ParseError> result = parser.parse("");

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("Empty or null"));
    }

    @Test
    void parse_shouldReturnFailure_forUnknownAI() {
        String raw = "\u001D0104602443829017211234567890123\u001D99XXXX";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("Unknown AI"));
    }

    @Test
    void parse_shouldReturnFailure_forInvalidAlphabet() {
        // AI 01 должен содержать только цифры
        String raw = "\u001D010460244382901A211234567890123";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("Invalid characters"));
    }

    @Test
    void parse_shouldReturnFailure_forInvalidAI92Length() {
        // AI 92 должен быть 44 или 88 символов
        String raw = "\u001D0104630015113059210000E8TCTC9KR\u001D91EE11\u001D92FqvG";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("AI 92 length"));
    }

}