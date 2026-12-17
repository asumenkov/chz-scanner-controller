package ru.promelectronika.chz.parser.gs1;

public enum AiType {
    FIXED,      // строго N символов
    VARIABLE    // до N символов, требует разделитель \u001D
}
