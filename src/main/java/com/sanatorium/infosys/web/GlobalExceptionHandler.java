package com.sanatorium.infosys.web;

import com.sanatorium.infosys.exception.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Бизнес-ошибки
    @ExceptionHandler({IllegalArgumentException.class, NotFoundException.class})
    public String domain(Exception e, HttpServletRequest request, RedirectAttributes ra) {
        ra.addFlashAttribute("error", e.getMessage());
        return "redirect:" + backTo(request);
    }

    // Отказ по правам
    @ExceptionHandler(AccessDeniedException.class)
    public String accessDenied(HttpServletRequest request, RedirectAttributes ra) {
        ra.addFlashAttribute("error", "Недостаточно прав для этого действия");
        return "redirect:" + backTo(request);
    }

    // Прочее
    @ExceptionHandler(Exception.class)
    public String unexpected(Exception e, HttpServletRequest request, RedirectAttributes ra) {
        log.error("Ошибка на {} : {}", request.getRequestURI(), e.toString(), e);
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            ra.addFlashAttribute("error", "Внутренняя ошибка, вернитесь на список пациентов");
            return "redirect:/patients";
        }
        ra.addFlashAttribute("error", "Внутренняя ошибка, попробуйте повторить действие");
        return "redirect:" + backTo(request);
    }

    private String backTo(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        return (referer != null && !referer.isBlank()) ? referer : "/patients";
    }
}

