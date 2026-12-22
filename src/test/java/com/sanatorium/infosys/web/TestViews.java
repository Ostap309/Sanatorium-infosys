package com.sanatorium.infosys.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.ViewResolver;

import java.util.Map;

public final class TestViews {

    /** Пустая вью: ничего не рендерит; redirect: превращает в настоящий RedirectView. */
    public static ViewResolver noop() {
        return (viewName, locale) -> viewName.startsWith("redirect:")
                ? new RedirectView(viewName.substring("redirect:".length()))
                : new View() {
            @Override public String getContentType() { return "text/html; charset=UTF-8"; }
            @Override public void render(Map<String, ?> model, HttpServletRequest request,
                                         HttpServletResponse response) { }
        };
    }

    /** Проставляет Authentication как principal запроса — ровно то, что читает контроллер. */
    public static RequestPostProcessor principal(Authentication authentication) {
        return request -> {
            request.setUserPrincipal(authentication);
            return request;
        };
    }

    private TestViews() { }
}
