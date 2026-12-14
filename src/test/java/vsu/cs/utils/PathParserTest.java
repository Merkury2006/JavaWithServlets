package vsu.cs.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vsu.cs.exception.ValidationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathParserTest {

    @Test
    @DisplayName("null и / дают пустой список")
    void emptyPaths() {
        assertTrue(PathParser.segments(null).isEmpty());
        assertTrue(PathParser.segments("").isEmpty());
        assertTrue(PathParser.segments("/").isEmpty());
    }

    @Test
    @DisplayName("Путь с одним сегментом")
    void singleSegment() {
        assertEquals(List.of("42"), PathParser.segments("/42"));
    }

    @Test
    @DisplayName("Вложенный путь разбивается на сегменты")
    void nestedSegments() {
        assertEquals(List.of("42", "cars"), PathParser.segments("/42/cars"));
    }

    @Test
    @DisplayName("Двойные и хвостовые слеши игнорируются")
    void ignoresEmptySegments() {
        assertEquals(List.of("42", "cars"), PathParser.segments("//42//cars/"));
    }

    @Test
    @DisplayName("id разбирается из числового сегмента")
    void parsesId() {
        assertEquals(42L, PathParser.id("42"));
    }

    @Test
    @DisplayName("Нечисловой id — ValidationException")
    void rejectsNonNumericId() {
        assertThrows(ValidationException.class, () -> PathParser.id("abc"));
    }
}
