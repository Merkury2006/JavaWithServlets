package vsu.cs.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vsu.cs.domain.OrderStatus;
import vsu.cs.exception.ValidationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParamParserTest {

    @Test
    @DisplayName("Статус разбирается по имени")
    void parsesStatus() {
        assertEquals(OrderStatus.NEW, ParamParser.status("NEW"));
    }

    @Test
    @DisplayName("Регистр не важен, пробелы обрезаются")
    void parsesStatusIgnoringCaseAndSpaces() {
        assertEquals(OrderStatus.IN_PROGRESS, ParamParser.status("  in_progress "));
    }

    @Test
    @DisplayName("Неизвестный статус — ValidationException")
    void rejectsUnknownStatus() {
        assertThrows(ValidationException.class, () -> ParamParser.status("PENDING"));
    }

    @Test
    @DisplayName("Пустой статус — ValidationException")
    void rejectsBlankStatus() {
        assertThrows(ValidationException.class, () -> ParamParser.status("  "));
        assertThrows(ValidationException.class, () -> ParamParser.status(null));
    }
}
