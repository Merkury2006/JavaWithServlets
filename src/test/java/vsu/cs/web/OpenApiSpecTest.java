package vsu.cs.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiSpecTest {

    private static final Path SPEC = Path.of("src/main/webapp/openapi.yaml");

    private static final List<String> EXPECTED_PATHS = List.of(
            "/api/ping",
            "/api/clients",
            "/api/clients/{id}",
            "/api/clients/{id}/cars",
            "/api/cars",
            "/api/cars/{id}",
            "/api/cars/{id}/orders",
            "/api/orders",
            "/api/orders/{id}",
            "/api/orders/{id}/status",
            "/api/orders/{id}/items",
            "/api/orders/{id}/items/{itemId}"
    );

    private static final List<String> HTTP_METHODS = List.of("get", "post", "put", "delete", "patch");

    @Test
    @DisplayName("openapi.yaml — валидный OpenAPI 3 документ")
    void specIsValidOpenApi() throws Exception {
        Map<String, Object> root = load();

        assertEquals("3.0.3", root.get("openapi"));
        assertNotNull(root.get("info"));
        assertNotNull(root.get("paths"));
    }

    @Test
    @DisplayName("Спека покрывает все эндпоинты приложения")
    void specCoversAllEndpoints() throws Exception {
        Map<String, Object> paths = paths();

        assertEquals(
                EXPECTED_PATHS.stream().sorted().toList(),
                paths.keySet().stream().sorted().toList());
    }

    @Test
    @DisplayName("У каждого пути есть хотя бы один HTTP-метод")
    @SuppressWarnings("unchecked")
    void everyPathHasHttpMethod() throws Exception {
        for (Map.Entry<String, Object> entry : paths().entrySet()) {
            Map<String, Object> item = (Map<String, Object>) entry.getValue();
            boolean hasMethod = item.keySet().stream().anyMatch(HTTP_METHODS::contains);
            assertTrue(hasMethod, "Нет HTTP-метода для " + entry.getKey());
        }
    }

    @Test
    @DisplayName("Все схемы, на которые ссылаются пути, описаны в components")
    @SuppressWarnings("unchecked")
    void allReferencedSchemasAreDefined() throws Exception {
        String content = Files.readString(SPEC);

        Map<String, Object> components = (Map<String, Object>) load().get("components");
        Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");

        int index = content.indexOf("#/components/schemas/");
        while (index >= 0) {
            int start = index + "#/components/schemas/".length();
            int end = start;
            while (end < content.length() && (Character.isLetterOrDigit(content.charAt(end)) || content.charAt(end) == '_')) {
                end++;
            }
            String schemaName = content.substring(start, end);
            assertTrue(schemas.containsKey(schemaName), "Схема не описана: " + schemaName);
            index = content.indexOf("#/components/schemas/", end);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> load() throws Exception {
        try (InputStream in = Files.newInputStream(SPEC)) {
            return new Yaml().load(in);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> paths() throws Exception {
        return (Map<String, Object>) load().get("paths");
    }
}
