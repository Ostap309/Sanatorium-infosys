package com.sanatorium.infosys.validation;

import java.util.regex.Pattern;

public final class PatientRules {

    public static final int FULL_NAME_MAX = 100;
    public static final int PHONE_MAX = 20;
    public static final int POLICY_MAX = 50;
    public static final int PASSWORD_MIN = 8;

    private static final Pattern FULL_NAME = Pattern.compile(
            "^(?:[А-ЯЁ][а-яё]+|[A-Z][a-z]+)(?:[-'][А-ЯЁ][а-яё]+|[-'][A-Z][a-z]+)*" +
                    "(\\s(?:[А-ЯЁ][а-яё]+|[A-Z][a-z]+)(?:[-'][А-ЯЁ][а-яё]+|[-'][A-Z][a-z]+)*){1,2}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9\\-\\s()]{7,20}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private PatientRules() {}

    public static String fullName(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isBlank())
            throw new IllegalArgumentException("Укажите ФИО");
        if (value.length() > FULL_NAME_MAX)
            throw new IllegalArgumentException("ФИО не более 100 символов");
        if (!FULL_NAME.matcher(value).matches())
            throw new IllegalArgumentException(
                    "ФИО должно содержать 2–3 слова, каждое с заглавной буквы; разрешены кириллица и латиница");
        return value;
    }

    public static String phone(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isBlank())
            throw new IllegalArgumentException("Укажите телефон");
        if (value.length() > PHONE_MAX || !PHONE.matcher(value).matches())
            throw new IllegalArgumentException("Некорректный телефон");
        return value;
    }

    public static String policy(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isBlank())
            throw new IllegalArgumentException("Укажите номер полиса");
        if (value.length() > POLICY_MAX)
            throw new IllegalArgumentException("Номер полиса не более 50 символов");
        return value;
    }

    public static String email(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isBlank())
            throw new IllegalArgumentException("Укажите email");
        if (!EMAIL.matcher(value).matches())
            throw new IllegalArgumentException("Некорректный email");
        return value;
    }
}
