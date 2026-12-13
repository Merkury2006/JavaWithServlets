package vsu.cs.utils;

import vsu.cs.domain.OrderStatus;
import vsu.cs.exception.ValidationException;

import java.util.Locale;

public final class ParamParser {

    private ParamParser() {
    }

    public static OrderStatus status(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Не указан статус");
        }
        try {
            return OrderStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Неизвестный статус: " + raw);
        }
    }
}
