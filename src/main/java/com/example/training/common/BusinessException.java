package com.example.training.common;

/** Нарушение бизнес-правила; сообщение показывается пользователю. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
