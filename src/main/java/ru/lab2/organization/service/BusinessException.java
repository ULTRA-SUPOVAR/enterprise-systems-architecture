package ru.lab2.organization.service;

import java.io.Serial;

/** Ошибка бизнес-правил. */
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }
}
