package ru.lab2.organization.web;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.lab2.organization.api.ApiModels;
import ru.lab2.organization.service.BusinessException;
import java.util.stream.Collectors;

/** Привязка форм и ответы об ошибках HTML и API. */
@ControllerAdvice
public class WebSupport {
    private static final Logger LOGGER = LoggerFactory.getLogger(WebSupport.class);
    private final HttpServletRequest request;

    public WebSupport(HttpServletRequest request) {
        this.request = request;
    }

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
    public Object notFound(EntityNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public Object badParameter() {
        return error(HttpStatus.BAD_REQUEST, "Некорректные данные запроса.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object invalidFields(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage()).sorted()
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(BusinessException.class)
    public Object business(BusinessException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public Object conflict(DataIntegrityViolationException exception) {
        LOGGER.warn("Конфликт изменения данных", exception);
        return error(HttpStatus.CONFLICT, "Данные изменились. Обновите данные и повторите операцию.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Object methodNotAllowed(HttpRequestMethodNotSupportedException exception) {
        request.setAttribute("supportedMethods", exception.getSupportedMethods());
        return error(HttpStatus.METHOD_NOT_ALLOWED, "Эта операция недоступна для данного HTTP-метода.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public Object unsupportedFormat() {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Используйте Content-Type: application/json или application/xml.");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Void> unacceptableFormat() {
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).build();
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object pageNotFound() {
        return error(HttpStatus.NOT_FOUND, "Ресурс не найден.");
    }

    @ExceptionHandler(Exception.class)
    public Object unexpected(Exception exception) {
        LOGGER.error("Ошибка обработки запроса", exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Не удалось выполнить операцию. Попробуйте позже.");
    }

    private Object error(HttpStatus status, String message) {
        String base = request.getContextPath() + "/api";
        if (request.getRequestURI().startsWith(base + "/")) {
            var response = ResponseEntity.status(status);
            if (request.getAttribute("supportedMethods") instanceof String[] methods) {
                response.header("Allow", String.join(", ", methods));
            }
            return response.body(new ApiModels.ApiError(status.value(), message,
                    ApiModels.links(base, request.getRequestURI(), null)));
        }
        ModelAndView view = new ModelAndView("error");
        view.setStatus(status);
        view.addObject("status", status.value());
        view.addObject("message", message);
        return view;
    }
}