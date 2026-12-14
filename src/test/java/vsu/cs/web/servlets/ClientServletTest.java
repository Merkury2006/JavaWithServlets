package vsu.cs.web.servlets;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vsu.cs.AppContainer;
import vsu.cs.AppFactory;
import vsu.cs.dto.web.response.CarResponse;
import vsu.cs.dto.web.response.ClientResponse;
import vsu.cs.exception.EntityNotFoundException;
import vsu.cs.web.AppContextListener;
import vsu.cs.web.FakeServletContext;
import vsu.cs.web.RecordingResponse;
import vsu.cs.web.TestHttp;
import vsu.cs.web.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClientServletTest {

    private AppContainer container;
    private ClientServlet servlet;

    @BeforeEach
    void setUp() throws Exception {
        container = AppFactory.createInMemory();

        ServletContext context = FakeServletContext.create();
        context.setAttribute(AppContextListener.CONTAINER_ATTRIBUTE, container);

        ServletConfig config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(context);

        servlet = new ClientServlet();
        servlet.init(config);
    }

    @Test
    @DisplayName("GET /api/clients отдаёт массив клиентов")
    void returnsAllClients() throws Exception {
        container.clientFacade.create("Иван", "+79990001122", "ivan@mail.ru");

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", null, null), resp.response());

        assertEquals(200, resp.status());
        ClientResponse[] clients = JsonMapper.fromJson(resp.body(), ClientResponse[].class);
        assertEquals(1, clients.length);
        assertEquals("Иван", clients[0].fullName());
    }

    @Test
    @DisplayName("GET /api/clients/{id} отдаёт одного клиента")
    void returnsClientById() throws Exception {
        container.clientFacade.create("Пётр", "+70000000000", "petr@mail.ru");

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/1", null), resp.response());

        assertEquals(200, resp.status());
        ClientResponse client = JsonMapper.fromJson(resp.body(), ClientResponse.class);
        assertEquals(1L, client.id());
        assertEquals("Пётр", client.fullName());
    }

    @Test
    @DisplayName("GET /api/clients/{id} для несуществующего — 404 и JSON с ошибкой")
    void returns404ForMissingClient() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/999", null), resp.response());

        assertEquals(404, resp.status());
        assertTrue(resp.body().contains("\"error\""), resp.body());
    }

    @Test
    @DisplayName("POST /api/clients создаёт клиента: 201, Location и тело")
    void createsClient() throws Exception {
        String json = "{\"fullName\":\"Анна\",\"phone\":\"+71112223344\",\"email\":\"anna@mail.ru\"}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", null, json), resp.response());

        assertEquals(201, resp.status());
        verify(resp.response()).setHeader("Location", "/api/clients/1");
        assertEquals("Анна", JsonMapper.fromJson(resp.body(), ClientResponse.class).fullName());
        assertEquals(1, container.clientFacade.getAll().size());
    }

    @Test
    @DisplayName("POST с пустым именем — 400")
    void rejectsBlankName() throws Exception {
        String json = "{\"fullName\":\"\",\"phone\":\"+7\",\"email\":\"a@b.c\"}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", null, json), resp.response());

        assertEquals(400, resp.status());
        assertTrue(resp.body().contains("error"), resp.body());
        assertEquals(0, container.clientFacade.getAll().size());
    }

    @Test
    @DisplayName("POST с битым JSON — 400")
    void rejectsMalformedJson() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", null, "{\"fullName\":"), resp.response());

        assertEquals(400, resp.status());
    }

    @Test
    @DisplayName("PUT /api/clients/{id} обновляет клиента")
    void updatesClient() throws Exception {
        container.clientFacade.create("Старое", "+70000000000", "old@mail.ru");
        String json = "{\"fullName\":\"Новое\",\"phone\":\"+79998887766\",\"email\":\"new@mail.ru\"}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("PUT", "/1", json), resp.response());

        assertEquals(200, resp.status());
        assertEquals("Новое", JsonMapper.fromJson(resp.body(), ClientResponse.class).fullName());
    }

    @Test
    @DisplayName("DELETE /api/clients/{id} отдаёт 204 и удаляет клиента")
    void deletesClient() throws Exception {
        container.clientFacade.create("Удаляемый", "+70000000000", "del@mail.ru");

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("DELETE", "/1", null), resp.response());

        assertEquals(204, resp.status());
        assertThrows(EntityNotFoundException.class, () -> container.clientFacade.get(1L));
    }

    @Test
    @DisplayName("Нечисловой id — 400")
    void rejectsNonNumericId() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/abc", null), resp.response());

        assertEquals(400, resp.status());
    }

    @Test
    @DisplayName("Неподдерживаемый метод — 405 от HttpServlet")
    void rejectsUnsupportedMethod() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("PATCH", null, null), resp.response());

        verify(resp.response()).sendError(anyInt(), anyString());
    }

    @Test
    @DisplayName("GET /api/clients/{id}/cars отдаёт машины клиента")
    void returnsCarsOfClient() throws Exception {
        container.clientFacade.create("Иван", "+7", "i@m.ru");
        container.carFacade.create(1L, "Lada", "Vesta", "А123ВС77", 2020);

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/1/cars", null), resp.response());

        assertEquals(200, resp.status());
        CarResponse[] cars = JsonMapper.fromJson(resp.body(), CarResponse[].class);
        assertEquals(1, cars.length);
        assertEquals("Lada", cars[0].brand());
    }

    @Test
    @DisplayName("GET /api/clients/{id}/cars для несуществующего клиента — 404")
    void returns404ForCarsOfMissingClient() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/999/cars", null), resp.response());

        assertEquals(404, resp.status());
    }

    @Test
    @DisplayName("Неизвестный вложенный путь — 404")
    void returns404ForUnknownNestedPath() throws Exception {
        container.clientFacade.create("Иван", "+7", "i@m.ru");

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/1/unknown", null), resp.response());

        assertEquals(404, resp.status());
    }
}
