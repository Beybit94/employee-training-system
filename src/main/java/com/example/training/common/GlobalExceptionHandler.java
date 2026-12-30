package com.example.training.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Нарушение бизнес-правила в POST-обработчике: возвращаем пользователя на исходную страницу
 * и показываем сообщение через flash-атрибут {@code error}.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public String handleBusiness(BusinessException e, HttpServletRequest request, HttpServletResponse response) {
        String target = safeRefererPath(request);
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("error", e.getMessage());
        RequestContextUtils.saveOutputFlashMap(target, request, response);
        return "redirect:" + target;
    }

    /** Берём только путь и query из Referer, чтобы не допустить open redirect на чужой хост. */
    static String safeRefererPath(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null || referer.isBlank()) {
            return "/";
        }
        try {
            URI uri = URI.create(referer);
            String path = uri.getRawPath();
            if (path == null || path.isEmpty() || !path.startsWith("/") || path.startsWith("//")) {
                return "/";
            }
            String contextPath = request.getContextPath();
            if (!contextPath.isEmpty() && path.startsWith(contextPath)) {
                path = path.substring(contextPath.length());
            }
            return uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
        } catch (IllegalArgumentException ex) {
            return "/";
        }
    }
}
