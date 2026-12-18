package ru.promelectronika.chz.parser.gs1;

import org.junit.jupiter.api.Test;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.ParseError;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Дополнительные кейсы парсера, не покрытые Gs1ParserImpTest:
 * null-вход, дата/партия (AI 17/10), AI 92 длиной 88, обрыв строки,
 * отсутствие обязательных полей, сохранение rawString.
 */
class Gs1ParserImplExtraTest {

    private final Gs1ParserImpl parser = new Gs1ParserImpl();

    @Test
    void parse_shouldReturnFailure_forNullInput() {
        Result<ParsedKm, ParseError> result = parser.parse(null);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("Empty or null"));
        assertNull(result.getErrorOrThrow().rawString());
    }

    @Test
    void parse_errorShouldCarryRawString() {
        String raw = "\u001D99XXXX";
        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertFalse(result.isSuccess());
        assertEquals(raw, result.getErrorOrThrow().rawString());
    }

    @Test
    void parse_shouldExtractDatesAndBatch() {
        // ␝01<gtin>␝17<expiry>␝10<batch>␝21<serial>
        String raw = "\u001D0104602443829017\u001D17251231\u001D10LOT42\u001D21SERIAL1";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertTrue(result.isSuccess(),
                result.isSuccess() ? "" : result.getErrorOrThrow().message());
        ParsedKm km = result.getOrThrow();

        assertEquals("04602443829017", km.gtin());
        assertEquals("SERIAL1", km.serial());
        assertEquals("251231", km.additionalData().get("17"));
        assertEquals("LOT42", km.additionalData().get("10"));
        assertEquals(2, km.additionalData().size()); // только 17 и 10, без 01/21
        assertTrue(km.validStructure());
    }

    @Test
    void parse_shouldRejectBatchWithDisallowedChars() {
        // Алфавит AI_10 — только [A-Za-z0-9], дефис недопустим (известное ограничение реализации)
        String raw = "\u001D0104602443829017\u001D10LOT-42\u001D21SERIAL1";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("Invalid characters for AI 10"));
    }

    @Test
    void parse_shouldAcceptCryptoTailOf88Chars() {
        String tail88 = "A".repeat(88);
        String raw = "\u001D0104630015113059\u001D21SERIAL\u001D91ABCD\u001D92" + tail88;

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertTrue(result.isSuccess(),
                result.isSuccess() ? "" : result.getErrorOrThrow().message());
        assertEquals(tail88, result.getOrThrow().cryptoTail());
        assertEquals("ABCD", result.getOrThrow().key());
    }

    @Test
    void parse_shouldRejectCryptoTailOfWrongLength() {
        String tail45 = "B".repeat(45); // не 44 и не 88
        String raw = "\u001D0104630015113059\u001D21SERIAL\u001D91ABCD\u001D92" + tail45;

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("AI 92 length"));
    }

    @Test
    void parse_shouldReturnFailure_forIncompleteAiAtEnd() {
        // Обрыв: есть только одна цифра AI в конце строки
        String raw = "\u001D0104602443829017\u001D21SERIAL1\u001D9";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("Incomplete AI"));
    }

    @Test
    void parse_shouldReturnFailure_forTruncatedFixedAi() {
        // AI 01 объявлен, но GTIN обрезан (7 цифр вместо 14)
        String raw = "\u001D010460244";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("Insufficient data for AI 01"));
    }

    @Test
    void parse_validStructureFalse_whenSerialMissing() {
        // Только GTIN, без серийного номера
        String raw = "\u001D0104602443829017";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertTrue(result.isSuccess());
        ParsedKm km = result.getOrThrow();
        assertEquals("04602443829017", km.gtin());
        assertNull(km.serial());
        assertFalse(km.validStructure());
    }

    @Test
    void parse_shouldKeepOriginalRawString_inParsedKm() {
        String raw = "\u001D0104602443829017\u001D21SERIAL1";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertTrue(result.isSuccess());
        assertEquals(raw, result.getOrThrow().rawString());
    }

    @Test
    void parse_shouldParseWithoutLeadingFnc1Marker() {
        // Строка без ведущего маркера GS — тоже должна парситься
        String raw = "010460244382901721SERIAL1";

        Result<ParsedKm, ParseError> result = parser.parse(raw);

        assertTrue(result.isSuccess(),
                result.isSuccess() ? "" : result.getErrorOrThrow().message());
        assertEquals("04602443829017", result.getOrThrow().gtin());
        assertEquals("SERIAL1", result.getOrThrow().serial());
    }
}
