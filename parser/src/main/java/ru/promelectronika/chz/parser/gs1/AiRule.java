package ru.promelectronika.chz.parser.gs1;

import java.util.regex.Pattern;

public enum AiRule {
    AI_01("01", AiType.FIXED, 14, Pattern.compile("[0-9]{14}"), "GTIN"),
    AI_10("10", AiType.VARIABLE, 20, Pattern.compile("[A-Za-z0-9]{1,20}"), "Batch/Lot"),
    AI_11("11", AiType.FIXED, 6, Pattern.compile("[0-9]{6}"), "Production Date (YYMMDD)"),
    AI_15("15", AiType.FIXED, 6, Pattern.compile("[0-9]{6}"), "Best Before Date (YYMMDD)"),
    AI_17("17", AiType.FIXED, 6, Pattern.compile("[0-9]{6}"), "Expiration Date (YYMMDD)"),
    AI_21("21", AiType.VARIABLE, 13, Pattern.compile("[A-Za-z0-9'+\\-]{1,13}"), "Serial Number"),
    AI_30("30", AiType.VARIABLE, 8, Pattern.compile("[0-9]{1,8}"), "Count"),
    AI_91("91", AiType.FIXED, 4, Pattern.compile("[A-Za-z0-9]{4}"), "Validation Key"),
//    AI_92("92", AiType.VARIABLE, 88, Pattern.compile("[A-Za-z0-9+/=]{44}|[A-Za-z0-9+/=]{88}"), "Crypto Tail"),
    AI_92("92", AiType.VARIABLE, 88, Pattern.compile("[A-Za-z0-9+/=]+"), "Crypto Tail"),
    AI_93("93", AiType.VARIABLE, 20, Pattern.compile("[A-Za-z0-9]{1,20}"), "Additional ID");

    private final String code;
    private final AiType type;
    private final int maxLength;
    private final Pattern alphabet;
    private final String description;

    AiRule(String code, AiType type, int maxLength, Pattern alphabet, String description) {
        this.code = code;
        this.type = type;
        this.maxLength = maxLength;
        this.alphabet = alphabet;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public AiType getType() {
        return type;
    }

    public int getMaxLength() {
        return maxLength;
    }

    public Pattern getAlphabet() {
        return alphabet;
    }

    public String getDescription() {
        return description;
    }

    public static AiRule findByCode(String code) {
        for (AiRule rule : values()) {
            if (rule.code.equals(code)) return rule;
        }
        return null;
    }
}
