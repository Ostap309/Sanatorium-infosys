package com.sanatorium.infosys.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionsTest {

    @Test
    void duplicateEmail_keepsMessage() {
        DuplicateEmailException e = new DuplicateEmailException("Email уже занят");
        assertEquals("Email уже занят", e.getMessage());
        assertInstanceOf(RuntimeException.class, e);
    }

    @Test
    void notFound_keepsMessage() {
        NotFoundException e = new NotFoundException("Пациент не найден");
        assertEquals("Пациент не найден", e.getMessage());
        assertInstanceOf(RuntimeException.class, e);
    }
}
