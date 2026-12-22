package com.sanatorium.infosys.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class PatientRulesTest {

    private static void assertRuleError(Runnable action, String expectedMessage) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, action::run);
        assertEquals(expectedMessage, e.getMessage());
    }

    // ---------- fullName ----------

    @Test
    void fullName_twoWords_passes() {
        assertEquals("Иванов Иван", PatientRules.fullName("Иванов Иван"));
    }

    @Test
    void fullName_threeWords_passes() {
        assertEquals("Иванов Иван Иванович", PatientRules.fullName("Иванов Иван Иванович"));
    }

    @Test
    void fullName_latinWords_passes() {
        assertEquals("John Smith", PatientRules.fullName("John Smith"));
    }

    @Test
    void fullName_hyphenatedWord_passes() {
        assertEquals("Петров-Водкин Иван", PatientRules.fullName("Петров-Водкин Иван"));
    }

    @Test
    void fullName_leadingAndTrailingSpaces_trimmed() {
        assertEquals("Иванов Иван", PatientRules.fullName("   Иванов Иван  "));
    }

    @Test
    void fullName_exactly100Chars_passes() {
        String name = word(32) + " " + word(33) + " " + word(33);
        assertEquals(name, PatientRules.fullName(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "иванов иван",
            "Иванов ИВАН",
            "Иванов",
            "Иванов Иван Иванович Петров",
            "Иванов Иван1",
            "Иванов-иван",
            "Иванов  Иван"
    })
    void fullName_invalidFormat_throwsWithFormatMessage(String value) {
        assertRuleError(() -> PatientRules.fullName(value),
                "ФИО должно содержать 2–3 слова, каждое с заглавной буквы; разрешены кириллица и латиница");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void fullName_blank_throwsWithBlankMessage(String value) {
        assertRuleError(() -> PatientRules.fullName(value), "Укажите ФИО");
    }

    @Test
    void fullName_over100Chars_throwsWithLengthMessage() {
        assertRuleError(() -> PatientRules.fullName("И".repeat(101)),
                "ФИО не более 100 символов");
    }

    // ---------- email ----------

    @Test
    void email_valid_passes() {
        assertEquals("patient@mail.ru", PatientRules.email("patient@mail.ru"));
    }

    @Test
    void email_singleCharDomain_passes() {
        assertEquals("a@b.c", PatientRules.email("a@b.c"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "без-собаки",
            "a@b",
            "a b@mail.ru",
            "a@@b.ru",
            "@mail.ru"
    })
    void email_invalid_throwsWithFormatMessage(String value) {
        assertRuleError(() -> PatientRules.email(value), "Некорректный email");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void email_blank_throwsWithBlankMessage(String value) {
        assertRuleError(() -> PatientRules.email(value), "Укажите email");
    }

    // ---------- phone ----------

    @Test
    void phone_withFormatting_passes() {
        assertEquals("+7 (900) 100-10-10", PatientRules.phone("+7 (900) 100-10-10"));
    }

    @Test
    void phone_digitsOnly_passes() {
        assertEquals("89001001010", PatientRules.phone("89001001010"));
    }

    @Test
    void phone_minimumSevenChars_passes() {
        assertEquals("1234567", PatientRules.phone("1234567"));
    }

    @Test
    void phone_exactly20Chars_passes() {
        String value = "+7900100101234567890";
        assertEquals(value, PatientRules.phone(value));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "12345",
            "телефон",
            "1234-56"
    })
    void placeholder_removed() {}

    @ParameterizedTest
    @ValueSource(strings = {"12345", "телефон", "1234-56x", "+7-900-100-10-1x"})
    void phone_invalidFormat_throwsWithInvalidMessage(String value) {
        assertRuleError(() -> PatientRules.phone(value), "Некорректный телефон");
    }

    @Test
    void phone_over20Chars_throwsWithInvalidMessage() {
        assertRuleError(() -> PatientRules.phone("790010010123456789012"),
                "Некорректный телефон");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void phone_blank_throwsWithBlankMessage(String value) {
        assertRuleError(() -> PatientRules.phone(value), "Укажите телефон");
    }

    // ---------- policy ----------

    @Test
    void policy_anyShortValue_passes() {
        assertEquals("POL-100000", PatientRules.policy("POL-100000"));
        assertEquals("abc", PatientRules.policy("abc"));
    }

    @Test
    void policy_exactly50Chars_passes() {
        String value = "x".repeat(50);
        assertEquals(value, PatientRules.policy(value));
    }

    @Test
    void policy_over50Chars_throwsWithLengthMessage() {
        assertRuleError(() -> PatientRules.policy("x".repeat(51)),
                "Номер полиса не более 50 символов");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void policy_blank_throwsWithBlankMessage(String value) {
        assertRuleError(() -> PatientRules.policy(value), "Укажите номер полиса");
    }

    private static String word(int length) {
        return "А" + "а".repeat(length - 1);
    }
}
