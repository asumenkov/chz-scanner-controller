package ru.promelectronika.chz.scanner.core.model;

import java.util.Map;

public record ParsedKm(
        String gtin,           // 14 цифр
        String serial,         // до 13 символов
        String key,            // AI 91, 4 символа
        String cryptoTail,     // AI 92, 44 или 88 символов
        String rawString,
        boolean validStructure, // предварительная проверка длин на этапе парсинга
        Map<String, String> additionalData
) {
}
