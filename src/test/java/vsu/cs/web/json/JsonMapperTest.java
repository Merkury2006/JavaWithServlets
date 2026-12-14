package vsu.cs.web.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vsu.cs.domain.OrderStatus;
import vsu.cs.dto.console.response.ClientResponse;
import vsu.cs.dto.console.response.WorkOrderResponse;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonMapperTest {

    @Test
    @DisplayName("Сериализует DTO в компактный JSON с порядком полей record-а")
    void serializesDto() throws Exception {
        String json = JsonMapper.toJson(new ClientResponse(1L, "Иван", "+79990001122", "ivan@mail.ru"));

        assertEquals("{\"id\":1,\"fullName\":\"Иван\",\"phone\":\"+79990001122\",\"email\":\"ivan@mail.ru\"}", json);
    }

    @Test
    @DisplayName("null-поля попадают в JSON как null")
    void serializesNulls() throws Exception {
        String json = JsonMapper.toJson(new ClientResponse(2L, "Пётр", null, null));

        assertEquals("{\"id\":2,\"fullName\":\"Пётр\",\"phone\":null,\"email\":null}", json);
    }

    @Test
    @DisplayName("LocalDateTime пишется строкой ISO-8601")
    void serializesLocalDateTimeAsIsoString() throws Exception {
        WorkOrderResponse response = new WorkOrderResponse(5L, 3L, OrderStatus.NEW,
                LocalDateTime.of(2026, 1, 2, 3, 4, 5), 1500.0);

        String json = JsonMapper.toJson(response);

        assertTrue(json.contains("\"createdAt\":\"2026-01-02T03:04:05\""), json);
        assertTrue(json.contains("\"status\":\"NEW\""), json);
    }

    @Test
    @DisplayName("Читает JSON обратно в DTO, включая enum по имени")
    void deserializesDto() throws Exception {
        String json = "{\"id\":5,\"carId\":3,\"status\":\"IN_PROGRESS\","
                + "\"createdAt\":\"2026-01-02T03:04:05\",\"totalPrice\":1500.5}";

        WorkOrderResponse response = JsonMapper.fromJson(json, WorkOrderResponse.class);

        assertEquals(5L, response.id());
        assertEquals(3L, response.carId());
        assertEquals(OrderStatus.IN_PROGRESS, response.status());
        assertEquals(LocalDateTime.of(2026, 1, 2, 3, 4, 5), response.createdAt());
        assertEquals(1500.5, response.totalPrice());
    }

    @Test
    @DisplayName("Сериализует коллекции как JSON-массив")
    void serializesCollections() throws Exception {
        String json = JsonMapper.toJson(List.of(
                new ClientResponse(1L, "A", "p1", "e1"),
                new ClientResponse(2L, "B", "p2", "e2")));

        assertEquals("[{\"id\":1,\"fullName\":\"A\",\"phone\":\"p1\",\"email\":\"e1\"},"
                + "{\"id\":2,\"fullName\":\"B\",\"phone\":\"p2\",\"email\":\"e2\"}]", json);
    }

    @Test
    @DisplayName("Битый JSON падает JsonProcessingException")
    void failsOnMalformedJson() {
        assertThrows(JsonProcessingException.class,
                () -> JsonMapper.fromJson("{\"id\":", ClientResponse.class));
    }

    @Test
    @DisplayName("Неизвестное поле в запросе — ошибка")
    void failsOnUnknownProperty() {
        String json = "{\"id\":1,\"fullName\":\"A\",\"phone\":\"p\",\"email\":\"e\",\"extra\":true}";

        assertThrows(JsonProcessingException.class, () -> JsonMapper.fromJson(json, ClientResponse.class));
    }

    @Test
    @DisplayName("Неизвестное значение enum — ошибка")
    void failsOnUnknownEnumValue() {
        String json = "{\"id\":1,\"carId\":1,\"status\":\"PENDING\","
                + "\"createdAt\":\"2026-01-02T03:04:05\",\"totalPrice\":0.0}";

        assertThrows(JsonProcessingException.class, () -> JsonMapper.fromJson(json, WorkOrderResponse.class));
    }
}
