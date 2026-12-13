package vsu.cs.utils;

import vsu.cs.exception.ValidationException;

import java.util.List;

public final class PathParser {

    private PathParser() {
    }

    public static List<String> segments(String pathInfo) {
        if (pathInfo == null || pathInfo.isEmpty() || pathInfo.equals("/")) {
            return List.of();
        }
        return List.of(pathInfo.split("/")).stream()
                .filter(segment -> !segment.isEmpty())
                .toList();
    }

    public static long id(String segment) {
        try {
            return Long.parseLong(segment);
        } catch (NumberFormatException e) {
            throw new ValidationException("Некорректный идентификатор: " + segment);
        }
    }
}
