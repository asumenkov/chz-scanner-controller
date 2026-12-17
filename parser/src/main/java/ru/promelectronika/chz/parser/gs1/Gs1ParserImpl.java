package ru.promelectronika.chz.parser.gs1;

import ru.promelectronika.chz.scanner.core.api.Gs1Parser;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.ParseError;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

import java.util.HashMap;
import java.util.Map;

public class Gs1ParserImpl implements Gs1Parser {

    private static final char GS_SEPARATOR = '\u001D';

    @Override
    public Result<ParsedKm, ParseError> parse(String raw) {
        if (raw == null || raw.isEmpty()) {
            return new Result.Failure<>(new ParseError("Empty or null input string", raw));
        }
        try {

            // 1. Отрезаем маркер GS1 в начале строки
            String s = raw;
            if (s.charAt(0) == GS_SEPARATOR) {
                s = s.substring(1);
            }

            // 2. Парсим AI
            Map<String, String> aiMap = new HashMap<>();
            int pos = 0;
            while (pos < s.length()) {
                // Проверяем, что есть хотя бы 2 символа для AI
                if (pos + 2 > s.length()) {
                    return new Result.Failure<>(new ParseError(
                            "Incomplete AI at end of string (position " + pos + ")", raw));
                }

                String aiCode = s.substring(pos, pos + 2);
                pos += 2;

                AiRule rule = AiRule.findByCode(aiCode);
                if (rule == null) {
                    return new Result.Failure<>(new ParseError(
                            "Unknown AI code: " + aiCode, raw));
                }

                String value;
                if (rule.getType() == AiType.FIXED) {
                    // Для FIXED AI читаем ровно maxLength символов
                    if (pos + rule.getMaxLength() > s.length()) {
                        return new Result.Failure<>(new ParseError(
                                "Insufficient data for AI " + aiCode +
                                        " (expected " + rule.getMaxLength() + " chars, got " +
                                        (s.length() - pos) + ")", raw));
                    }
                    value = s.substring(pos, pos + rule.getMaxLength());
                    pos += rule.getMaxLength();
                } else {
                    // Для VARIABLE AI ищем разделитель \u001D
                    int end = s.indexOf(GS_SEPARATOR, pos);
                    if (end == -1) {
                        // Разделителя нет - читаем до конца строки
                        value = s.substring(pos);
                        pos = s.length();
                    } else {
                        value = s.substring(pos, end);
                        pos = end + 1; // пропускаем разделитель
                    }
                }

                // НОВОЕ: Пропускаем разделитель \u001D, если он есть после AI
                if (pos < s.length() && s.charAt(pos) == GS_SEPARATOR) {
                    pos++;
                }

                // Валидируем алфавит
                if (!rule.getAlphabet().matcher(value).matches()) {
                    return new Result.Failure<>(new ParseError(
                            "Invalid characters for AI " + aiCode + ": '" + value + "'", raw));
                }

                // Специальная проверка для AI 92 (44 или 88 символов)
                if (aiCode.equals("92") && value.length() != 44 && value.length() != 88) {
                    return new Result.Failure<>(new ParseError(
                            "AI 92 length must be 44 or 88, got " + value.length(), raw));
                }

                aiMap.put(aiCode, value);
            }

            // 5. Извлекаем известные поля
            String gtin = aiMap.get("01");
            String serial = aiMap.get("21");
            String key = aiMap.get("91");
            String cryptoTail = aiMap.get("92");

            // 6. Формируем additionalData (всё, кроме 01, 21, 91, 92)
            Map<String, String> additionalData = new HashMap<>();
            for (Map.Entry<String, String> entry : aiMap.entrySet()) {
                if (!entry.getKey().equals("01") &&
                        !entry.getKey().equals("21") &&
                        !entry.getKey().equals("91") &&
                        !entry.getKey().equals("92")) {
                    additionalData.put(entry.getKey(), entry.getValue());
                }
            }

            // 7. Проверяем обязательные поля
            boolean validStructure = (gtin != null && serial != null);

            ParsedKm parsedKm = new ParsedKm(
                    gtin,
                    serial,
                    key,
                    cryptoTail,
                    raw,
                    validStructure,
                    additionalData
            );

            return new Result.Success<>(parsedKm);

        } catch (Exception e) {
            return new Result.Failure<>(new ParseError(
                    "Unexpected error during parsing: " + e.getMessage(), raw));
        }
    }
}
