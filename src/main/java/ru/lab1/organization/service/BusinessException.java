package ru.lab1.organization.service;

import jakarta.ejb.ApplicationException;

import java.io.Serial;

/** Ожидаемая ошибка бизнес-правил с откатом транзакции. */
@ApplicationException(rollback = true)
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }
}
