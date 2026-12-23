package ru.lab2.organization.web;

import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Привязка полей форм и обработка ошибок MVC. */
@ControllerAdvice
public class WebSupport {
    private static final Logger LOGGER = LoggerFactory.getLogger(WebSupport.class);

    @InitBinder({"departmentForm", "employeeForm"})
    public void configureBinding(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        if ("departmentForm".equals(binder.getObjectName())) {
            binder.setAllowedFields("name", "description", "parentId");
        } else {
            binder.setAllowedFields("fullName", "email", "jobTitle", "departmentId");
        }
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ModelAndView notFound(EntityNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView badParameter() {
        return error(HttpStatus.BAD_REQUEST, "Некорректный параметр запроса.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ModelAndView conflict(DataIntegrityViolationException exception) {
        LOGGER.warn("Конфликт изменения данных", exception);
        return error(HttpStatus.CONFLICT, "Данные изменились. Обновите страницу и повторите операцию.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ModelAndView methodNotAllowed() {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "Эта операция недоступна для данного HTTP-метода.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ModelAndView pageNotFound() {
        return error(HttpStatus.NOT_FOUND, "Страница не найдена.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView unexpected(Exception exception) {
        LOGGER.error("Ошибка обработки запроса", exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Не удалось выполнить операцию. Попробуйте позже.");
    }

    private ModelAndView error(HttpStatus status, String message) {
        ModelAndView view = new ModelAndView("error");
        view.setStatus(status);
        view.addObject("status", status.value());
        view.addObject("message", message);
        return view;
    }
}
