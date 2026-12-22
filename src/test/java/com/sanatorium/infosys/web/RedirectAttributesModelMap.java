package com.sanatorium.infosys.web;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler advice = new GlobalExceptionHandler();

    private record Result(String view, RedirectAttributes ra) { }

    private HttpServletRequest request(String method, String referer) {
        MockHttpServletRequest req = new MockHttpServletRequest(method, "/somewhere");
        if (referer != null) req.addHeader("Referer", referer);
        return req;
    }

    private Result invoke(Exception e, HttpServletRequest req) {
        RedirectAttributes ra = new RedirectAttributesModelMap();
        String view = advice.domain(e, req, ra);
        return new Result(view, ra);
    }

    @Test
    void domainException_redirectsToReferer_withMessage() {
        Result r = invoke(new IllegalArgumentException("Нельзя назначать процедуру в прошлом"),
                request("POST", "/patient/1"));

        assertEquals("redirect:/patient/1", r.view());
        assertEquals(Map.of("error", "Нельзя назначать процедуру в прошлом"), r.ra().getFlashAttributes());
    }

    @Test
    void domainException_withoutReferer_fallsBackToPatients() {
        Result r = invoke(new IllegalArgumentException("Недопустимое поле"),
                request("POST", null));

        assertEquals("redirect:/patients", r.view());
    }

    @Test
    void domainException_blankReferer_fallsBackToPatients() {
        Result r = invoke(new IllegalArgumentException("Недопустимое поле"),
                request("POST", "   "));

        assertEquals("redirect:/patients", r.view());
    }

    @Test
    void domainException_alsoHandlesNotFound() {
        Result r = invoke(new com.sanatorium.infosys.exception.NotFoundException("Пациент не найден"),
                request("GET", "/patient/1"));

        assertEquals("redirect:/patient/1", r.view());
        assertEquals("Пациент не найден", r.ra().getFlashAttributes().get("error"));
    }

    @Test
    void accessDenied_standardMessage() {
        RedirectAttributes ra = new RedirectAttributesModelMap();

        String view = advice.accessDenied(request("POST", "/patient/1"), ra);

        assertEquals("redirect:/patient/1", view);
        assertEquals("Недостаточно прав для этого действия", ra.getFlashAttributes().get("error"));
    }

    @Test
    void unexpected_onGet_redirectsToPatientsList() {
        RedirectAttributes ra = new RedirectAttributesModelMap();

        String view = advice.unexpected(new RuntimeException("boom"),
                request("GET", "/patient/1"), ra);

        assertEquals("redirect:/patients", view);
        assertEquals("Внутренняя ошибка, вернитесь на список пациентов",
                ra.getFlashAttributes().get("error"));
    }

    @Test
    void unexpected_onPost_redirectsBackToReferer() {
        RedirectAttributes ra = new RedirectAttributesModelMap();

        String view = advice.unexpected(new RuntimeException("boom"),
                request("POST", "/patient/1"), ra);

        assertEquals("redirect:/patient/1", view);
        assertEquals("Внутренняя ошибка, попробуйте повторить действие",
                ra.getFlashAttributes().get("error"));
    }
}
