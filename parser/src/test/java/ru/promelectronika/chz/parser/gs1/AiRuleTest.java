package ru.promelectronika.chz.parser.gs1;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AiRuleTest {

    @Test
    void findByCode_returnsMatchingRule() {
        assertEquals(AiRule.AI_01, AiRule.findByCode("01"));
        assertEquals(AiRule.AI_21, AiRule.findByCode("21"));
        assertEquals(AiRule.AI_91, AiRule.findByCode("91"));
        assertEquals(AiRule.AI_92, AiRule.findByCode("92"));
        assertEquals(AiRule.AI_93, AiRule.findByCode("93"));
        assertEquals(AiRule.AI_10, AiRule.findByCode("10"));
        assertEquals(AiRule.AI_17, AiRule.findByCode("17"));
    }

    @Test
    void findByCode_unknownCode_returnsNull() {
        assertNull(AiRule.findByCode("99"));
        assertNull(AiRule.findByCode(""));
        assertNull(AiRule.findByCode("0"));
    }

    @Test
    void fixedRules_haveExpectedLengthsAndTypes() {
        assertEquals(AiType.FIXED, AiRule.AI_01.getType());
        assertEquals(14, AiRule.AI_01.getMaxLength());

        assertEquals(AiType.FIXED, AiRule.AI_11.getType());
        assertEquals(6, AiRule.AI_11.getMaxLength());

        assertEquals(AiType.FIXED, AiRule.AI_15.getType());
        assertEquals(6, AiRule.AI_15.getMaxLength());

        assertEquals(AiType.FIXED, AiRule.AI_17.getType());
        assertEquals(6, AiRule.AI_17.getMaxLength());

        assertEquals(AiType.FIXED, AiRule.AI_91.getType());
        assertEquals(4, AiRule.AI_91.getMaxLength());
    }

    @Test
    void variableRules_haveExpectedMaxLenAndTypes() {
        assertEquals(AiType.VARIABLE, AiRule.AI_21.getType());
        assertEquals(13, AiRule.AI_21.getMaxLength());

        assertEquals(AiType.VARIABLE, AiRule.AI_10.getType());
        assertEquals(20, AiRule.AI_10.getMaxLength());

        assertEquals(AiType.VARIABLE, AiRule.AI_92.getType());
        assertEquals(88, AiRule.AI_92.getMaxLength());
    }

    @Test
    void gtinAlphabet_onlyFourteenDigits() {
        assertTrue(AiRule.AI_01.getAlphabet().matcher("04602443829017").matches());
        assertFalse(AiRule.AI_01.getAlphabet().matcher("0460244382901A").matches());
        assertFalse(AiRule.AI_01.getAlphabet().matcher("0460244382901").matches());   // коротко
        assertFalse(AiRule.AI_01.getAlphabet().matcher("046024438290177").matches()); // длинно
    }

    @Test
    void serialAlphabet_allowsAllowedSpecialChars() {
        assertTrue(AiRule.AI_21.getAlphabet().matcher("57f1GAyFZB5gV").matches());
        assertTrue(AiRule.AI_21.getAlphabet().matcher("A+1'2-3").matches());
        assertFalse(AiRule.AI_21.getAlphabet().matcher("").matches());
        assertFalse(AiRule.AI_21.getAlphabet().matcher("abc def").matches()); // пробел недопустим
    }

    @Test
    void metadata_fieldsArePopulated() {
        for (AiRule rule : AiRule.values()) {
            assertNotNull(rule.getCode());
            assertNotNull(rule.getType());
            assertNotNull(rule.getDescription());
            assertNotNull(rule.getAlphabet());
            assertTrue(rule.getMaxLength() > 0);
            assertEquals(rule.name(), "AI_" + rule.getCode());
        }
    }
}
